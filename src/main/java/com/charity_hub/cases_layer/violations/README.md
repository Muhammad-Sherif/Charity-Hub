# Violations Layer - Anti-Pattern Examples

This directory contains examples of **architectural violations and anti-patterns**. These files demonstrate what **NOT to do** in software architecture.

## ⚠️ WARNING

**DO NOT use these patterns in production code!** These are intentionally bad examples created for educational purposes.

---

## Violations Included

### 1. ViolationController.java
**Violation:** Layer Skipping / Direct Repository Access

**What it shows:**
- Controller directly accesses Repository (skips Service layer)
- Business logic in Presentation layer
- Violates separation of concerns

**Why it's wrong:**
- Bypasses service layer - no single place for business logic
- Hard to test business rules
- Hard to reuse logic from other entry points
- Breaks layered architecture principle

**Correct approach:** Controller → Service → Repository

---

### 2. ViolationService.java
**Violation:** Wrong Dependency Direction

**What it shows:**
- Service depends on Presentation layer DTOs (CreateCaseRequest, CaseResponse)
- Dependencies flowing upward instead of downward
- Service coupled to HTTP/REST concerns

**Why it's wrong:**
- Violates Dependency Inversion Principle
- Service can't be reused from non-HTTP contexts
- Changes to presentation layer break service layer
- Tight coupling to framework concerns

**Correct approach:** Service should have its own DTOs, Presentation layer converts between HTTP DTOs and Service DTOs

---

### 3. GodObjectUserService.java
**Violation:** God Object Anti-Pattern

**What it shows:**
- **12 dependencies** injected into one service
- **1000-2000 lines** of code in a single class
- Handles: registration, login, password management, verification, roles, permissions, account management, notifications, etc.

**Why it's wrong:**
- Violates Single Responsibility Principle
- Testing nightmare - need to mock 12 dependencies
- Hard to understand and maintain
- Any change can break multiple features
- Cannot scale individual operations

**Correct approach:** Split into focused services:
- UserRegistrationService
- UserAuthenticationService
- PasswordManagementService
- UserVerificationService
- UserProfileService
- UserRoleService
- AccountManagementService

---

### 4. GodObjectOrderService.java
**Violation:** God Object Anti-Pattern (Order Domain)

**What it shows:**
- **12 dependencies** injected
- **1500-2000 lines** of code
- Handles: order creation, validation, payment processing, inventory management, shipping, cancellation, refunds, notifications, loyalty points, analytics, etc.

**Why it's wrong:**
- Too many responsibilities in one class
- Complex interactions between multiple services
- Impossible to test all edge cases
- Risky changes - any modification can break multiple features
- Cannot scale operations independently

**Correct approach:** Split into domain aggregates:
- OrderCreationService
- OrderPaymentService
- OrderShippingService
- OrderCancellationService
- OrderRefundService
- OrderTrackingService
- OrderNotificationService

OR use Domain-Driven Design:
- Order Aggregate (handles order lifecycle)
- Payment Aggregate (handles payment processing)
- Shipment Aggregate (handles shipping)
- Use Cases for each operation
- Domain Events for cross-aggregate communication

---

### 5. HardToTestCheckoutService.java
**Violation:** Complex Function with Too Many Dependencies

**What it shows:**
- Single function `processCheckout()` depends on **4 services**
- Complex business logic with multiple branching paths
- Side effects (notifications)
- Requires 20+ test cases to cover all scenarios

**Dependencies:**
1. InventoryService - Check stock availability
2. PricingService - Calculate prices, discounts, loyalty tiers
3. LoyaltyPointsService - Redeem loyalty points
4. NotificationService - Send alerts and summaries

**Why it's wrong:**
- Massive test setup - need to configure 4 mocks correctly
- Brittle tests - implementation details leak into tests
- Hard to understand - test is longer than the code
- Easy to miss edge cases
- Slow test execution

**Test complexity example:**
```java
// Need to mock all 4 services
when(inventoryService.getAvailableStock(productId1)).thenReturn(50);
when(inventoryService.getAvailableStock(productId2)).thenReturn(20);
when(pricingService.getProductPrice(productId1)).thenReturn(BigDecimal.valueOf(20));
when(pricingService.calculateBulkDiscount(productId1, 6)).thenReturn(BigDecimal.valueOf(12));
when(pricingService.getCustomerLoyaltyTier(customerId)).thenReturn("GOLD");
when(loyaltyPointsService.getCustomerPoints(customerId)).thenReturn(5000);
when(loyaltyPointsService.canRedeemPoints(customerId, anyInt())).thenReturn(true);
// ... and then verify all interactions
```

**Correct approach:** Split function into smaller, focused functions:
- `validateInventory(items)` → InventoryValidator (1 dependency)
- `calculatePricing(items, customerId)` → PricingCalculator (1 dependency)
- `applyLoyaltyPoints(total, customerId)` → LoyaltyPointsHandler (1 dependency)
- `sendNotifications(result)` → NotificationHandler (1 dependency)

Each function can be tested independently with only 1-2 mocks!

---

## Key Lessons

### Single Responsibility Principle (SRP)
A class should have only one reason to change. God objects violate this by having multiple responsibilities.

### Dependency Management
- Too many dependencies = testing nightmare
- Aim for 3-5 dependencies maximum per class
- More dependencies = sign of too many responsibilities

### Layered Architecture
- Dependencies should flow downward: Presentation → Service → Data
- Each layer should only depend on the layer below it
- Never skip layers or create circular dependencies

### Testability
- If a class is hard to test, it's probably doing too much
- Mock count correlates with complexity
- Complex test setup = sign of poor design

### SOLID Principles
All these violations break SOLID principles:
- **S**ingle Responsibility - God objects do too much
- **O**pen/Closed - Hard to extend without modifying
- **L**iskov Substitution - N/A for these examples
- **I**nterface Segregation - Clients forced to depend on unused methods
- **D**ependency Inversion - Wrong dependency directions

---

## How to Use These Examples

1. **Code Reviews**: Reference these when reviewing code
2. **Training**: Show new developers what to avoid
3. **Refactoring**: Use as "before" examples when refactoring
4. **Architecture Discussions**: Demonstrate why clean architecture matters

---

## Correct Patterns to Follow

Instead of these violations, see the correct implementations:

- **Layered Architecture**: `/v1/cases-layer` (CaseController → CaseService → CaseRepository)
- **Hexagonal Architecture**: `/v1/cases-hexa` (Clean separation of ports and adapters)
- **Onion Architecture**: `/v1/cases-onion` and `/v2/cases` (Domain-centric design)

All three demonstrate proper:
- Separation of concerns
- Dependency management
- Single responsibility
- Testability
- Clean architecture principles

---

## Summary Table

| File | Violation Type | Dependencies | Lines of Code | Main Problem |
|------|---------------|--------------|---------------|--------------|
| ViolationController | Layer Skipping | 1 (Repository) | ~100 | Bypasses service layer |
| ViolationService | Wrong Dependencies | 1 (Repository) | ~100 | Depends on presentation DTOs |
| GodObjectUserService | God Object | 12 services | 1000-2000 | Too many responsibilities |
| GodObjectOrderService | God Object | 12 services | 1500-2000 | Too many responsibilities |
| HardToTestCheckoutService | Complex Function | 4 services | ~500 | Hard to test |

---

**Remember:** These are examples of what **NOT** to do. Always follow clean architecture principles and SOLID design!
