# Habit Module

## 1. Overview

The Habit Module manages the creation, consultation, modification, and archival of user habits.

It follows a layered architecture based on Spring Boot:

**Controller → Service → Repository → PostgreSQL**

Each layer has a specific responsibility:

- **Controller:** receives HTTP requests, validates input, and returns HTTP responses.
- **Service:** implements the business logic and coordinates operations.
- **Repository:** provides database access through Spring Data JPA.
- **Entity:** represents the persistent data model.
- **DTO:** defines the data exchanged between the API and its clients.

## 2. Package structure

The module uses the following backend packages:

```text
com.habittracker.backend
├── controller/
│   ├── UserController.java
│   ├── HabitController.java
│   └── HabitConfigurationController.java
├── dto/
│   ├── CreateHabitRequest.java
│   ├── UpdateHabitRequest.java
│   ├── HabitResponse.java
│   ├── CreateHabitConfigurationRequest.java
│   └── HabitConfigurationResponse.java
├── entity/
│   ├── User.java
│   ├── Habit.java
│   ├── HabitConfiguration.java
│   ├── HabitSchedule.java
│   └── HabitScheduleId.java
├── enums/
│   ├── FrequencyType.java
│   └── TrackingType.java
```

## 3. Habit entity

The `Habit` entity represents a habit registered by a user.

Its main attributes are:

| Attribute | Description |
|---|---|
| `id` | Unique habit identifier. |
| `user` | User who owns the habit. |
| `name` | Habit name. |
| `description` | Optional habit description. |
| `color` | Optional color identifier. |
| `isActive` | Indicates whether the habit is active. |
| `createdAt` | Creation timestamp. |
| `updatedAt` | Last modification timestamp. |

The relationship between `User` and `Habit` is many-to-one: a user can have multiple habits, while each habit belongs to one user.

The database manages the creation and update timestamps through column defaults and a database trigger.

## 4. Data Transfer Objects

The module uses three DTOs.

### CreateHabitRequest

Defines the information required to create a habit:

- `name`
- `description`
- `color`

Validation rules:

- The name cannot be blank.
- The name cannot exceed 100 characters.
- The color cannot exceed 20 characters.

### UpdateHabitRequest

Defines the information accepted when updating a habit. It uses the same fields and validation rules as `CreateHabitRequest`.

### HabitResponse

Defines the information returned by the API:

- `id`
- `userId`
- `name`
- `description`
- `color`
- `isActive`
- `createdAt`
- `updatedAt`

Entities are not returned directly to API clients. The controller maps them to response DTOs.

## 5. Repository

`HabitRepository` extends `JpaRepository<Habit, Long>`.

It provides standard persistence operations and two additional queries:

- `findAllByUser_Id(userId)`: retrieves habits belonging to a user.
- `findByIdAndUser_Id(habitId, userId)`: retrieves a specific habit only if it belongs to the specified user.

The second query helps prevent accessing a habit through another user's URL.

## 6. Business logic

`HabitService` implements the following operations:

### Create habit

1. Checks whether the specified user exists.
2. Removes leading and trailing whitespace from the habit name.
3. Creates a new `Habit` associated with the user.
4. Persists the habit.

### List habits

1. Checks whether the user exists.
2. Retrieves the user's habits.

### Get habit by ID

Retrieves a habit using both its identifier and its owner's identifier. If no matching habit exists, a `ResourceNotFoundException` is thrown.

### Update habit

Retrieves the habit belonging to the specified user and updates its name, description, and color.

### Archive habit

Changes `isActive` to `false`. The record remains in the database; it is not physically deleted.

Write operations use `@Transactional`. Read operations use `@Transactional(readOnly = true)`.

## 7. REST API

The controller base path is:

`/api/users/{userId}/habits`

| HTTP method | Endpoint | Description | Expected status |
|---|---|---|---|
| POST | `/api/users/{userId}/habits` | Create a habit. | 201 Created |
| GET | `/api/users/{userId}/habits` | List a user's habits. | 200 OK |
| GET | `/api/users/{userId}/habits/{habitId}` | Retrieve a specific habit. | 200 OK |
| PUT | `/api/users/{userId}/habits/{habitId}` | Update a habit. | 200 OK |
| PATCH | `/api/users/{userId}/habits/{habitId}/archive` | Archive a habit. | 200 OK |

The controller delegates business operations to `HabitService` and converts the resulting entities into `HabitResponse` objects.

## 8. Error handling

`GlobalExceptionHandler` centralizes API exception handling.

The module uses:

- `ResourceNotFoundException` for missing users or habits.
- `MethodArgumentNotValidException` for invalid request data.

The expected HTTP responses are:

- `400 Bad Request`: request validation failed.
- `404 Not Found`: the requested resource does not exist or does not belong to the specified user.

## 9. Current implementation considerations

- A user can currently register multiple habits with the same name.
- Archiving a habit changes its active state without deleting its database record.
- The current user ID in the URL is used for resource scoping. Authentication and authorization have not yet been implemented.
- The list operation currently retrieves the user's habits without filtering archived records.

## 10. Implementation status

The Habit entity, DTOs, repository, service, and REST controller have been implemented.

Habit creation has been verified through an HTTP request and PostgreSQL inspection.

Additional endpoint tests and the correction of timestamp values in the JSON response remain pending.

## 11. Habit configuration module

The Habit Configuration module manages how a habit is tracked over time.

Each configuration belongs to a habit and defines:

- `trackingType`: BOOLEAN or QUANTITY.
- `frequencyType`: DAILY, SPECIFIC_DAYS, or WEEKLY_TARGET.
- `targetValue`: required for quantity-based tracking.
- `unit`: measurement unit for quantity-based tracking.
- `weeklyTargetCount`: required for weekly target frequency.
- `effectiveFrom`: date when the configuration becomes active.
- `effectiveUntil`: exclusive end date of the configuration.

Configuration history is preserved. Updating a configuration creates a new record instead of overwriting the previous one.

The effective date ranges use an inclusive start and exclusive end. This allows consecutive configurations without overlapping periods.

### Habit schedules

`HabitSchedule` stores the selected weekdays for configurations using `SPECIFIC_DAYS`.

Days follow the ISO-8601 convention:

- Monday = 1
- Sunday = 7

The combination of configuration ID and weekday forms the embedded primary key.

### Business rules

- BOOLEAN tracking does not require a target value or unit.
- QUANTITY tracking requires a positive target value and a non-empty unit.
- DAILY frequency does not require selected weekdays.
- SPECIFIC_DAYS requires unique weekdays between 1 and 7.
- WEEKLY_TARGET requires a weekly target between 1 and 7.
- Configuration updates are scheduled for future dates.
- Configuration history cannot contain overlapping effective periods.
- The application uses the `America/Mexico_City` timezone.

## 12. Configuration REST API

Base path:

`/api/users/{userId}/habits/{habitId}/configurations`

| HTTP method | Endpoint | Description | Expected status |
|---|---|---|---|
| POST | `/api/users/{userId}/habits/{habitId}/configurations` | Create an initial configuration. | 201 Created |
| GET | `/api/users/{userId}/habits/{habitId}/configurations/current?date=YYYY-MM-DD` | Retrieve the configuration active on a date. | 200 OK |
| PUT | `/api/users/{userId}/habits/{habitId}/configurations` | Schedule a future configuration update. | 200 OK |

The service verifies habit ownership before accessing or modifying its configurations.

## 13. Implementation status

The Habit Configuration entity, schedule entity, DTOs, repositories, service, and REST controller have been implemented.

Manual HTTP tests have verified configuration creation, date-based retrieval, future updates, validation errors, and habit ownership isolation.