# Cases Module - Business & API Documentation

## Business Purpose

The Cases module manages **charity fundraising campaigns** (similar to platforms like GoFundMe, Kickstarter for charity, or LaunchGood).

## Business Domain

### What is a Case?

A **case** represents a fundraising campaign for someone in need. It's created by charity organizations to raise money for specific causes.

**Example:** "Medical treatment for Ahmed" or "Housing for displaced family"

Each case contains:
- **Title & Description**: What the need is
- **Goal Amount**: How much money is needed (e.g., $10,000)
- **Documents**: Medical reports, proof of need, photos
- **Tags**: Categories (medical, education, emergency, etc.)
- **Zakat Flag**: Whether Islamic Zakat donations are accepted

### Case Status Lifecycle

- **Draft**: Being prepared, not visible to public
- **Opened**: Published and accepting donations
- **Closed**: Fundraising completed (goal reached or time expired)

### Contributions (Donations)

Donors contribute money to help the case through a multi-step process:

**Contribution Flow:**
1. **Pledge**: Donor commits to contribute an amount
2. **Pay**: Donor submits payment proof (bank transfer receipt, etc.)
3. **Confirm**: Admin verifies and confirms the payment was received
4. **Auto-close**: When goal is reached, case may close automatically

**Contribution Statuses:**
- **Pending**: Contribution pledged but not paid
- **Paid**: Payment proof submitted, awaiting confirmation
- **Confirmed**: Payment verified and accepted

### Real-World Example

```
Case: "Emergency Surgery for Sara"
- Goal: $15,000
- Description: "Sara needs urgent heart surgery..."
- Documents: [medical_report.pdf, doctor_letter.pdf]
- Status: Opened
- Accepts Zakat: Yes

Contributions:
1. Ali pledges $500 → Pays → Admin confirms → $500 received
2. Fatima pledges $1,000 → Pays → Admin confirms → $1,500 total
3. ... continues until $15,000 goal reached
4. Case automatically closes when funded
```

### Business Rules

- Only **draft** cases can be deleted
- Only **opened** cases can receive contributions
- Contributions must be **confirmed by admins** to count toward the goal
- Cases track **progress** (total raised, percentage funded, remaining amount)
- System sends **notifications** when cases open/close or contributions are made

---

## Available Implementations

The Cases module has **three different implementations**, each demonstrating a different architectural pattern:

1. **cases** (Onion Architecture) - `/v1/cases-onion` and `/v2/cases`
2. **cases_hexa** (Hexagonal Architecture) - `/v1/cases-hexa`
3. **cases_layer** (Layered Architecture) - `/v1/cases-layer`

All three implement the same business logic with different structural patterns.

---

## API Endpoints

### Case Management APIs

#### 1. Create Case
```http
POST /v1/cases-layer
POST /v1/cases-hexa
POST /v1/cases-onion
POST /v2/cases
```

**Description:** Create a new fundraising case

**Permission:** `CREATE_CASES` or `FULL_ACCESS`

**Request Body:**
```json
{
  "title": "Emergency Surgery for Sara",
  "description": "Sara needs urgent heart surgery...",
  "goal": 15000,
  "publish": true,
  "acceptZakat": true,
  "documents": [
    "https://example.com/medical_report.pdf",
    "https://example.com/doctor_letter.pdf"
  ]
}
```

**Response:**
```json
{
  "caseCode": 12345
}
```

---

#### 2. Get Case by Code
```http
GET /v1/cases-layer/{caseCode}
GET /v1/cases-hexa/{caseCode}
GET /v1/cases-onion/{caseCode}
GET /v2/cases/{caseCode}
```

**Description:** Retrieve details of a specific case

**Permission:** Public

**Response:**
```json
{
  "caseCode": 12345,
  "title": "Emergency Surgery for Sara",
  "description": "Sara needs urgent heart surgery...",
  "goal": 15000,
  "status": "OPENED",
  "acceptZakat": true,
  "documents": ["url1", "url2"],
  "tags": ["medical", "emergency"],
  "creationDate": "2024-01-15T10:00:00Z",
  "lastUpdated": "2024-01-15T10:00:00Z",
  "totalContributions": 5000,
  "numberOfContributions": 10
}
```

---

#### 3. Get All Cases
```http
GET /v1/cases-layer?status=OPENED
GET /v1/cases-hexa?status=OPENED
```

**Description:** Retrieve all cases, optionally filtered by status

**Permission:** Public

**Query Parameters:**
- `status` (optional): Filter by case status (DRAFT, OPENED, CLOSED)

**Response:**
```json
[
  {
    "caseCode": 12345,
    "title": "Emergency Surgery for Sara",
    "status": "OPENED",
    ...
  }
]
```

---

#### 4. Get Draft Cases
```http
GET /v1/cases-layer/drafts
```

**Description:** Retrieve all draft cases (Layered architecture only)

**Permission:** `CREATE_CASES` or `FULL_ACCESS`

**Response:** Array of case objects

---

#### 5. Update Case
```http
PUT /v1/cases-layer/{caseCode}
PUT /v1/cases-hexa/{caseCode}
PUT /v1/cases-onion/{caseCode}
PUT /v2/cases/{caseCode}
```

**Description:** Update an existing case

**Permission:** `CREATE_CASES` or `FULL_ACCESS`

**Request Body:**
```json
{
  "title": "Updated Title",
  "description": "Updated description",
  "goal": 20000,
  "acceptZakat": true,
  "documents": ["url1", "url2"]
}
```

**Response:** Updated case object

---

#### 6. Delete Draft Case
```http
DELETE /v1/cases-layer/{caseCode}
DELETE /v1/cases-hexa/{caseCode}
DELETE /v1/cases-onion/{caseCode}
DELETE /v2/cases/{caseCode}
```

**Description:** Delete a case (only works for DRAFT status)

**Permission:** `CREATE_CASES` or `FULL_ACCESS`

**Response:** `204 No Content`

---

#### 7. Change Case Status
```http
PATCH /v1/cases-layer/{caseCode}/status
PATCH /v1/cases-hexa/{caseCode}/status
PATCH /v1/cases-onion/{caseCode}/status
PATCH /v2/cases/{caseCode}/status
```

**Description:** Change case status (DRAFT → OPENED → CLOSED)

**Permission:** `CREATE_CASES` or `FULL_ACCESS`

**Request Body:**
```json
{
  "status": "OPENED"
}
```

**Response:** Updated case object

---

### Contribution APIs

#### 8. Make a Contribution
```http
POST /v1/cases-layer/{caseCode}/contributions
POST /v1/cases-hexa/{caseCode}/contributions
POST /v1/cases-onion/{caseCode}/contributions
POST /v2/cases/{caseCode}/contributions
```

**Description:** Create a contribution (donation pledge) for a case

**Permission:** Public

**Request Body:**
```json
{
  "contributorId": "550e8400-e29b-41d4-a716-446655440000",
  "amount": 500
}
```

**Response:**
```json
{
  "id": "660e8400-e29b-41d4-a716-446655440000"
}
```

---

#### 9. Get Case Contributions
```http
GET /v1/cases-layer/{caseCode}/contributions
```

**Description:** Get all contributions for a specific case (Layered architecture only)

**Permission:** Public

**Response:** Array of contribution objects

---

#### 10. Pay Contribution
```http
PATCH /v1/cases-layer/contributions/{contributionId}/pay
PATCH /v1/cases-hexa/contributions/{contributionId}/pay
PATCH /v1/cases-onion/contributions/{contributionId}/pay
PATCH /v2/cases/contributions/{contributionId}/pay
```

**Description:** Submit payment proof for a contribution

**Permission:** Public (contributor only)

**Request Body:**
```json
{
  "paymentProof": "https://example.com/receipt.pdf"
}
```

**Response:**
```json
{
  "id": "660e8400-e29b-41d4-a716-446655440000"
}
```

---

#### 11. Confirm Contribution
```http
PATCH /v1/cases-layer/contributions/{contributionId}/confirm
PATCH /v1/cases-hexa/contributions/{contributionId}/confirm
PATCH /v1/cases-onion/contributions/{contributionId}/confirm
PATCH /v2/cases/contributions/{contributionId}/confirm
```

**Description:** Admin confirms that payment was received

**Permission:** `CONFIRM_CONTRIBUTION` or `FULL_ACCESS`

**Response:**
```json
{
  "id": "660e8400-e29b-41d4-a716-446655440000"
}
```

---

### Onion Architecture Specific APIs

#### 12. Get Case with Progress
```http
GET /v1/cases-onion/{caseCode}/progress
```

**Description:** Get case with detailed funding progress information

**Permission:** Public

**Response:**
```json
{
  "caseCode": 12345,
  "title": "Emergency Surgery for Sara",
  "goal": 15000,
  "totalContributions": 8500,
  "remainingAmount": 6500,
  "percentageFunded": 56.67,
  "isFunded": false
}
```

---

#### 13. Get Contribution with Case
```http
GET /v1/cases-onion/contributions/{contributionId}/with-case
```

**Description:** Get contribution along with associated case details

**Permission:** Public

**Response:**
```json
{
  "contributionId": "660e8400-e29b-41d4-a716-446655440000",
  "amount": 500,
  "caseCode": 12345,
  "caseTitle": "Emergency Surgery for Sara"
}
```

---

## Shared API (Module Interface)

The Cases module also exposes a shared API (ICasesAPI) for inter-module communication:

```java
List<ContributionDTO> getUsersContributions(UUID userId)
List<ContributionDTO> getNotConfirmedContributions(UUID userId)
List<ContributionDTO> getUsersContributions(List<UUID> usersIds)
List<CaseDTO> getCasesByCodes(List<Integer> casesCodes)
```

These are used internally by other modules (e.g., Accounts, Notifications) to query case and contribution data.

---

## Architecture Comparison

| Architecture | Route Prefix | Controller → Service Pattern |
|--------------|--------------|------------------------------|
| **Layered** | `/v1/cases-layer` | Controller → Service → Repository |
| **Hexagonal** | `/v1/cases-hexa` | Controller → Use Case Port → Handler |
| **Onion v1** | `/v1/cases-onion` | Controller → Application Service |
| **Onion v2** | `/v2/cases` | Controller → Individual Use Case Handlers |

All implementations provide the same business functionality with different structural approaches.
