# Backend Testing Guide

## 1. Requirements

Before running the backend, make sure the following tools are installed:

- Java 21
- Docker
- Docker Compose
- Maven (the project includes Maven Wrapper)
- PostgreSQL client (`psql`) for database inspection
- `curl` for HTTP requests

## 2. Start PostgreSQL

From the repository root, start the database:

```bash
docker compose up -d
```

Check the container status:

```bash
docker compose ps
```

The PostgreSQL container should be running and healthy.

The development database uses:

| Parameter | Value |
|---|---|
| Container | `habit-tracker-postgres` |
| Image | `postgres:17` |
| Database | `habit_tracker` |
| Username | `habit_user` |
| Host port | `5432` |

The database data is persisted using a Docker volume.

**Important:** Avoid `docker compose down -v` when you want to preserve development data. The `-v` option removes associated volumes.

## 3. Configure environment variables

The backend reads database credentials from environment variables.

The recommended local configuration is a `.env` file in the repository root:

```dotenv
DB_URL=jdbc:postgresql://localhost:5432/habit_tracker
DB_USERNAME=habit_user
DB_PASSWORD=your_local_database_password
```

Do not commit this file to Git. It contains local credentials.

From the `backend/` directory, load the variables:

```bash
set -a
source ../.env
set +a
```

## 4. Run the backend

From the `backend/` directory:

```bash
./mvnw spring-boot:run
```

Wait until Spring Boot reports that the application has started.

The backend is available at:

`http://localhost:8080`

To stop the application, press `Ctrl + C`.

## 5. Create a test user

Open another terminal and execute:

```bash
curl -i -X POST http://localhost:8080/api/users \
-H "Content-Type: application/json" \
-d '{"email":"habit-test@example.com"}'
```

Expected HTTP status:

`201 Created`

Save the returned user ID. It will be used in the following requests.

If the email already exists, use a different email address.

## 6. Create a habit

Replace `USER_ID` with the actual user identifier:

```bash
curl -i -X POST http://localhost:8080/api/users/USER_ID/habits \
-H "Content-Type: application/json" \
-d '{
  "name": "Leer",
  "description": "Leer 20 páginas diariamente",
  "color": "#22C55E"
}'
```

Expected HTTP status:

`201 Created`

The response should contain the habit identifier, user identifier, name, description, color, active status, and timestamps.

Save the returned habit ID for subsequent requests.

## 7. Inspect the database

To inspect the habits stored in PostgreSQL:

```bash
docker exec -it habit-tracker-postgres psql \
-U habit_user -d habit_tracker \
-c "SELECT id, user_id, name, is_active FROM habits ORDER BY id;"
```

To inspect creation and update timestamps:

```bash
docker exec -it habit-tracker-postgres psql \
-U habit_user -d habit_tracker \
-c "SELECT id, name, created_at, updated_at FROM habits ORDER BY id DESC LIMIT 5;"
```

These queries allow verification that the API requests are reflected in the database.

## 8. Verified creation test

On November 19, 2026, the following request was successfully executed:

```http
POST /api/users/4/habits
```

Request body:

```json
{
  "name": "Leer",
  "description": "Leer 20 páginas diariamente",
  "color": "#22C55E"
}
```

Observed HTTP status:

`201 Created`

The response included:

```json
{
  "id": 4,
  "userId": 4,
  "name": "Leer",
  "description": "Leer 20 páginas diariamente",
  "color": "#22C55E",
  "isActive": true,
  "createdAt": null,
  "updatedAt": null
}
```

A subsequent PostgreSQL query confirmed that the record existed and that both timestamp columns had been populated by the database.

Four test records were observed, all associated with user ID `4` and all active.

**Known issue:** Although PostgreSQL stores the timestamps correctly, the creation response currently returns `null` for `createdAt` and `updatedAt`. This behavior must be corrected and retested.

## 9. Additional endpoint tests

The following requests define the remaining manual tests.

### List habits

```bash
curl -i http://localhost:8080/api/users/USER_ID/habits
```

Expected status: `200 OK`.

### Retrieve one habit

```bash
curl -i http://localhost:8080/api/users/USER_ID/habits/HABIT_ID
```

Expected status: `200 OK`.

### Update a habit

```bash
curl -i -X PUT \
http://localhost:8080/api/users/USER_ID/habits/HABIT_ID \
-H "Content-Type: application/json" \
-d '{
  "name": "Leer diariamente",
  "description": "Leer 30 páginas",
  "color": "#16A34A"
}'
```

Expected status: `200 OK`.

### Archive a habit

```bash
curl -i -X PATCH \
http://localhost:8080/api/users/USER_ID/habits/HABIT_ID/archive
```

Expected status: `200 OK`.

Verify that `is_active` changes to `false` in PostgreSQL.

## 10. Error tests

The following cases should also be verified:

| Scenario | Expected status |
|---|---|
| Empty habit name | 400 Bad Request |
| Habit name exceeding 100 characters | 400 Bad Request |
| Nonexistent user | 404 Not Found |
| Nonexistent habit | 404 Not Found |
| Habit belonging to a different user | 404 Not Found |

## 11. Test status

| Test | Status |
|---|---|
| PostgreSQL container startup | Verified |
| Backend startup | Verified |
| Database connection | Verified |
| User creation | Verified |
| Habit creation | Verified |
| Habit persistence in PostgreSQL | Verified |
| Timestamp persistence in PostgreSQL | Verified |
| Habit listing | Verified |
| Habit retrieval by ID | Verified |
| Habit update | Verified |
| Habit archival | Verified |
| Empty habit name validation | Verified |
| Nonexistent user | Verified |
| Nonexistent habit | Verified |
| Cross-user habit access | Verified |

Update this section as additional tests are executed and verified.

## 12. Habit configuration tests

The configuration endpoints use the following base path:

`/api/users/{USER_ID}/habits/{HABIT_ID}/configurations`

Replace `USER_ID` and `HABIT_ID` with existing identifiers belonging to the same user.

### Create a daily quantity-based configuration

```bash
curl -i -X POST \
http://localhost:8080/api/users/USER_ID/habits/HABIT_ID/configurations \
-H "Content-Type: application/json" \
-d '{
  "trackingType": "QUANTITY",
  "frequencyType": "DAILY",
  "targetValue": 20,
  "unit": "pages",
  "weeklyTargetCount": null,
  "effectiveFrom": "2027-01-01",
  "daysOfWeek": []
}'
```

Expected status: `201 Created`.

### Retrieve the configuration active on a date

```bash
curl -i \
"http://localhost:8080/api/users/USER_ID/habits/HABIT_ID/configurations/current?date=2027-01-01"
```

Expected status: `200 OK` when a configuration is active on the requested date.

If no configuration is active on that date, the endpoint returns `404 Not Found`.

### Schedule a future configuration update

```bash
curl -i -X PUT \
http://localhost:8080/api/users/USER_ID/habits/HABIT_ID/configurations \
-H "Content-Type: application/json" \
-d '{
  "trackingType": "QUANTITY",
  "frequencyType": "DAILY",
  "targetValue": 30,
  "unit": "pages",
  "weeklyTargetCount": null,
  "effectiveFrom": "2027-01-15",
  "daysOfWeek": []
}'
```

Expected status: `200 OK`.

The previous configuration is closed at the new configuration's effective date. The new configuration is stored as a separate record.

### Weekly target configuration

Example request body:

```json
{
  "trackingType": "BOOLEAN",
  "frequencyType": "WEEKLY_TARGET",
  "targetValue": null,
  "unit": null,
  "weeklyTargetCount": 4,
  "effectiveFrom": "2027-01-01",
  "daysOfWeek": []
}
```

Expected status: `201 Created`.

### Specific weekdays configuration

Example request body:

```json
{
  "trackingType": "BOOLEAN",
  "frequencyType": "SPECIFIC_DAYS",
  "targetValue": null,
  "unit": null,
  "weeklyTargetCount": null,
  "effectiveFrom": "2027-01-01",
  "daysOfWeek": [1, 3, 5]
}
```

Expected status: `201 Created`.

Days use ISO-8601 numbering: Monday = 1 and Sunday = 7.

### Verified validation and ownership tests

| Scenario | Expected status | Result |
|---|---|---|
| Weekly target greater than 7 | 400 Bad Request | Verified |
| Duplicate weekdays | 400 Bad Request | Verified |
| Accessing another user's habit | 404 Not Found | Verified |
| Retrieving a date without an active configuration | 404 Not Found | Verified |

### Database inspection

Inspect configuration history:

```bash
docker exec -it habit-tracker-postgres psql \
-U habit_user -d habit_tracker \
-c "SELECT id, habit_id, tracking_type, frequency_type, target_value, weekly_target_count, effective_from, effective_until FROM habit_configurations ORDER BY habit_id, effective_from;"
```

Inspect configured weekdays:

```bash
docker exec -it habit-tracker-postgres psql \
-U habit_user -d habit_tracker \
-c "SELECT configuration_id, day_of_week FROM habit_schedules ORDER BY configuration_id, day_of_week;"
```

These queries help verify that configuration history is preserved and schedules are associated with the correct configuration.

**Note:** The examples use illustrative dates and identifiers. Use future effective dates when creating or updating configurations, according to the application's validation rules.