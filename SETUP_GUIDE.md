# Charity Hub - Setup Guide for IntelliJ IDEA

## Prerequisites Check

- [x] Java 21+ (You have Java 25 installed)
- [ ] MongoDB
- [ ] Firebase Admin credentials
- [ ] IntelliJ IDEA

## Step-by-Step Setup

### 1. Start MongoDB using Docker

The easiest way to run MongoDB locally is using Docker Compose:

```bash
# Start MongoDB in detached mode
docker-compose up -d

# Verify MongoDB is running
docker ps | grep charity-hub-mongo
```

This will start MongoDB on `localhost:27017` with:
- Username: `admin`
- Password: `admin123`
- Database: `charity_db`

To stop MongoDB later:
```bash
docker-compose down
```

### 2. Set Up Firebase Admin SDK

#### Option A: Get Real Firebase Credentials (Recommended for production)

1. Go to [Firebase Console](https://console.firebase.google.com/)
2. Create a new project or select an existing one
3. Go to Project Settings > Service Accounts
4. Click "Generate new private key"
5. Download the JSON file
6. Rename it to `adminsdk.json`
7. Move it to `cert/adminsdk.json` in the project root

#### Option B: Use Test Mode (For development only)

The application is already configured with `firebase.test-mode=true` in application.properties, which means Firebase is optional for testing. However, you still need a dummy file:

```bash
# Create a minimal dummy Firebase credentials file
cat > cert/adminsdk.json << 'EOF'
{
  "type": "service_account",
  "project_id": "test-project",
  "private_key_id": "test-key-id",
  "private_key": "-----BEGIN PRIVATE KEY-----\ntest\n-----END PRIVATE KEY-----\n",
  "client_email": "test@test-project.iam.gserviceaccount.com",
  "client_id": "123456789",
  "auth_uri": "https://accounts.google.com/o/oauth2/auth",
  "token_uri": "https://oauth2.googleapis.com/token",
  "auth_provider_x509_cert_url": "https://www.googleapis.com/oauth2/v1/certs"
}
EOF
```

### 3. Configure IntelliJ IDEA

#### Import the Project

1. Open IntelliJ IDEA
2. Click `File > Open`
3. Navigate to `/Users/mohamed.sherif/Downloads/charity_hub-main`
4. Click `Open`
5. IntelliJ will auto-detect it as a Gradle project and import dependencies

#### Set Environment Variables

1. Click `Run > Edit Configurations...`
2. Click the `+` button and select `Application`
3. Set:
   - **Name**: `CharityHubApplication`
   - **Main class**: `com.charity_hub.CharityHubApplication`
   - **Environment variables**: Click the folder icon and add:
     ```
     MONGO_USERNAME=admin
     MONGO_PASSWORD=admin123
     ```
4. Click `Apply` and `OK`

#### Alternative: Using .env file

1. Copy the example file:
   ```bash
   cp .env.example .env
   ```

2. Install the "EnvFile" plugin in IntelliJ:
   - Go to `File > Settings > Plugins`
   - Search for "EnvFile"
   - Install and restart IntelliJ

3. In Run Configuration:
   - Enable "Enable EnvFile"
   - Add the `.env` file

### 4. Build the Project

Using IntelliJ:
1. Click `View > Tool Windows > Gradle`
2. Expand `charity_hub > Tasks > build`
3. Double-click `build`

Or using terminal:
```bash
./gradlew build
```

### 5. Run the Application

#### From IntelliJ:
1. Find `CharityHubApplication.java` in `src/main/java/com/charity_hub/`
2. Right-click and select `Run 'CharityHubApplication'`

Or use the Run Configuration you created earlier.

#### From Terminal:
```bash
./gradlew bootRun
```

The application will start on `http://localhost:8080`

### 6. Verify the Setup

Check if the application is running:
```bash
curl http://localhost:8080/actuator/health
```

You should see:
```json
{"status":"UP"}
```

## Troubleshooting

### Issue: "Cannot connect to MongoDB"
- Verify MongoDB is running: `docker ps | grep mongo`
- Check MongoDB logs: `docker logs charity-hub-mongo`
- Ensure port 27017 is not already in use: `lsof -i :27017`

### Issue: "Firebase initialization failed"
- Verify `cert/adminsdk.json` exists
- Check the file has valid JSON format
- If using test mode, ensure `firebase.test-mode=true` in application.properties

### Issue: "Port 8080 already in use"
- Find the process: `lsof -i :8080`
- Kill it: `kill -9 <PID>`
- Or change the port in application.properties: `server.port=8081`

### Issue: Gradle build fails
- Ensure you're using Java 21+: `java -version`
- Clean build: `./gradlew clean build`
- Make gradlew executable: `chmod +x gradlew`

## Quick Start Commands

```bash
# 1. Start MongoDB
docker-compose up -d

# 2. Build the project
./gradlew build

# 3. Run the application
./gradlew bootRun
```

## Next Steps

Once the application is running, you can:
- Access the API at `http://localhost:8080`
- Check health endpoint: `http://localhost:8080/actuator/health`
- View metrics: `http://localhost:8080/actuator/metrics`
- Test HTTP endpoints using the files in `http-tests/` directory

For API documentation and testing, check the `http-tests/auth-webservices.http` file.
