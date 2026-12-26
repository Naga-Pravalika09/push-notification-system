# Push Notification System — System Design

## 1. Project Overview

The Push Notification System is a full-stack application
that enables external services to send push notifications
to registered user devices through Firebase Cloud Messaging
(FCM).

The system supports reusable notification templates,
asynchronous delivery, retry handling, multiple devices
per user and searchable notification history.

## 2. Functional Requirements

### 2.1 Device Management

- Register a device against an authenticated user.
- Support WEB, ANDROID and IOS platforms.
- Support multiple devices per user.
- Prevent duplicate device registrations.
- Remove registered devices.
- Handle expired and invalid FCM tokens.

### 2.2 Template Management

- Create, retrieve, update and delete notification templates.
- Maintain unique template names.
- Support placeholders in title, body and optional link.
- Provide a notification preview using sample variables.

### 2.3 Notification Delivery

- Accept notification requests through REST APIs.
- Validate users, templates and required variables.
- Enforce a maximum rendered title length of 65 characters.
- Enforce a maximum rendered body length of 240 characters.
- Process notifications asynchronously.
- Deliver notifications to all registered devices.
- Retry transient failures up to a configured limit.
- Record failures when users have no registered devices.

### 2.4 Notification History

- Maintain QUEUED, SENT and FAILED statuses.
- Store delivery attempts and failure reasons.
- Store FCM message IDs for successful submissions.
- Filter notifications by user, status and date range.
- Support pagination with newest notifications first.

### 2.5 Dashboard

- Display sent and failed notification counts for today.
- Display sent and failed counts for the last seven days.
- Display recent notifications with their statuses.

### 2.6 Test Notifications

- Send test notifications to a user or raw device token.
- Support templates and custom messages.
- Display delivery results and errors.

## 3. Non-Functional Requirements

### 3.1 Security

- Protect all backend APIs using JWT authentication,
  except /actuator/health.
- Implement role-based authorization.
- Keep credentials outside the source code repository.
- Validate incoming requests.

### 3.2 Performance

- Return HTTP 202 Accepted without waiting for FCM.
- Support efficient filtering over 100,000+ records.
- Use appropriate database indexes and pagination.

### 3.3 Reliability

- Persist pending notification jobs in MySQL.
- Recover pending jobs after application restarts.
- Retry transient delivery failures.
- Track delivery results separately for each device.

### 3.4 Maintainability

- Follow a layered architecture.
- Use DTOs for API requests and responses.
- Implement centralized exception handling.
- Separate Firebase integration behind an interface.
- Maintain environment-specific configurations.

### 3.5 Quality and Testing

- Achieve at least 80% backend line coverage.
- Achieve at least 60% service-layer mutation score.
- Implement integration tests for all APIs.
- Execute end-to-end tests successfully three consecutive
  times without fixed sleeps.
- Automate build and testing using GitHub Actions.

## 4. High-Level Architecture

### 4.1 Architectural Style

The application follows a modular monolithic architecture
with layered separation and asynchronous background
processing.

The REST API and background worker run inside the same
Spring Boot application. MySQL provides persistent storage
for application data and notification delivery jobs.

### 4.2 Component Diagram

```mermaid
flowchart TD

    UI[React Frontend]
    EXT[External Services]

    subgraph APP[Spring Boot Application]
        AUTH[JWT Authentication and Authorization]
        CTRL[REST Controllers]
        SVC[Service Layer]
        REPO[Repository Layer]
        WORKER[Background Worker]
        CLIENT[FcmClient Interface]
        MOCK[Mock FCM Client]
        REAL[Firebase Admin SDK Adapter]
    end

    subgraph DB[MySQL Database]
        DATA[(Users, Devices, Templates and Notifications)]
        QUEUE[(Delivery Job Queue)]
    end

    FCM[Firebase Cloud Messaging]
    DEVICE[Browser and Mobile Devices]

    UI -->|HTTPS with JWT| AUTH
    EXT -->|HTTPS with JWT| AUTH

    AUTH --> CTRL
    CTRL --> SVC
    SVC --> REPO

    REPO -->|Read and write| DATA
    REPO -->|Enqueue delivery jobs| QUEUE

    WORKER -->|Claim pending jobs| QUEUE
    WORKER -->|Send notification| CLIENT

    CLIENT -->|Development and testing| MOCK
    CLIENT -->|Real delivery| REAL

    REAL --> FCM
    FCM --> DEVICE

    CLIENT -->|Delivery result| WORKER
    WORKER -->|Update job status| QUEUE
    WORKER -->|Update notification status| DATA
```

### 4.3 Architectural Decisions

#### Modular Monolith

A modular monolith simplifies development, deployment,
debugging and transaction management.

The application maintains separate responsibilities for
device management, template management, notification
processing and Firebase integration.

This structure allows individual components to be
extracted into independent services if future traffic
requires separate scaling.

#### Database-Backed Queue

MySQL is used as a persistent job queue.

Notification records and delivery jobs are created
within the same database transaction.

This ensures that a notification cannot be committed
without its intended delivery jobs, except when no
registered devices exist and the notification is
immediately marked as FAILED.

The background worker periodically claims pending jobs
and processes them independently of the HTTP request.

#### Firebase Integration

Firebase communication is abstracted behind an
FcmClient interface.

Two implementations are provided by configuration:

- MockFcmClient for local development and automated tests.
- FirebaseFcmClient for real notification delivery.

The service layer depends on the interface, allowing
the integration implementation to change independently.

## 5. Database Design

### 5.1 Database Selection

MySQL 8.4 with the InnoDB storage engine is used for
relational storage, transaction management, row-level
locking and persistent asynchronous job processing.

All timestamps are stored and processed in UTC.

### 5.2 Entity Relationship Diagram

```mermaid
erDiagram
    APP_USER ||--o{ DEVICE : registers
    APP_USER o|--o{ NOTIFICATION : receives
    PUSH_TEMPLATE o|--o{ NOTIFICATION : generates
    NOTIFICATION ||--o{ NOTIFICATION_DELIVERY : contains
    DEVICE o|--o{ NOTIFICATION_DELIVERY : targets

    APP_USER {
        bigint id PK
        varchar name
        varchar email UK
        varchar role
        timestamp created_at
    }

    DEVICE {
        bigint id PK
        bigint user_id FK
        varchar token UK
        varchar platform
        timestamp created_at
        timestamp last_seen_at
    }

    PUSH_TEMPLATE {
        bigint id PK
        varchar name UK
        varchar title
        text body
        varchar link_url
        timestamp created_at
        timestamp updated_at
        boolean is_deleted
    }

    NOTIFICATION {
        bigint id PK
        bigint user_id FK
        bigint template_id FK
        json variables
        varchar rendered_title
        varchar rendered_body
        varchar rendered_link
        varchar status
        int attempts
        text last_error
        timestamp created_at
        timestamp sent_at
    }

    NOTIFICATION_DELIVERY {
        bigint id PK
        bigint notification_id FK
        bigint device_id FK
        varchar raw_token
        varchar status
        int attempts
        timestamp next_retry_at
        varchar fcm_message_id
        text last_error
        timestamp created_at
        timestamp updated_at
        timestamp sent_at
    }
```

### 5.3 Schema Design Decisions

#### app_user

Maintains application users and supports validation
of notification recipients.

Each user can register multiple devices and receive
multiple notifications.

#### device

Stores FCM registration tokens and their associated
platforms.

A unique, case-sensitive token constraint prevents
duplicate device registrations.

Repeated registration of the same token by its owner
updates the last_seen_at timestamp.

Invalid registrations are removed when Firebase
returns an UNREGISTERED response.

#### push_template

Stores reusable notification templates with placeholders.

Template names are unique.

Soft deletion prevents deleted templates from being
used for new requests while preserving historical
references.

#### notification

Represents a single notification request.

Rendered content is stored to preserve historical
accuracy when templates are modified.

The variables column uses JSON to support different
placeholder combinations.

The user_id is nullable for raw-token tests.

The template_id is nullable for custom test messages.

#### notification_delivery

Represents an individual delivery job for a target device.

This table also serves as the persistent job queue.

A unique constraint on notification_id and device_id
prevents duplicate jobs for the same registered device
within a notification.

Device deletion uses ON DELETE SET NULL to preserve
delivery history. Pending jobs whose registered device
has been removed fail without being sent.

Raw test tokens are retained only while required for
processing and cleared after completion.

### 5.4 Notification Status Lifecycle

| Status | Description |
|--------|-------------|
| QUEUED | Waiting for processing or retry |
| SENT | All targeted devices accepted by FCM |
| FAILED | Terminal failure for one or more targets, or no registered devices |

A notification remains QUEUED while any delivery job
is pending.

Individual delivery records preserve successful and
failed outcomes for multi-device notifications.

### 5.5 Database Indexes

| Table | Index columns | Purpose |
|-------|---------------|---------|
| device | user_id | Retrieve registered devices |
| device | token UNIQUE | Prevent duplicate registrations |
| push_template | name UNIQUE | Fast template lookup |
| push_template | is_deleted, created_at, id | List active templates |
| notification | created_at, id | Newest-first history |
| notification | user_id, created_at, id | User history filtering |
| notification | status, created_at, id | Status and date filtering |
| notification_delivery | status, next_retry_at, id | Retrieve eligible jobs |
| notification_delivery | notification_id, device_id UNIQUE | Prevent duplicate device jobs and retrieve results |

Indexes support filtering and pagination over more
than 100,000 notification records.

Query performance will be verified using EXPLAIN ANALYZE
against seeded data.

## 6. API Contracts

### 6.1 Common API Conventions

- Base path: /api
- Request and response format: JSON
- Authentication: JWT Bearer token
- Timestamp format: ISO 8601 UTC
- Default page number: 0
- Default page size: 20
- Maximum page size: 100
- Default ordering: created_at DESC, id DESC

All endpoints require a valid JWT except
GET /actuator/health.

Required headers for JSON requests:

```http
Authorization: Bearer <JWT_TOKEN>
Content-Type: application/json
```

### 6.2 Register Device

POST /api/devices

Access: Authenticated user

Request:

```json
{
  "token": "example-fcm-registration-token",
  "platform": "WEB"
}
```

Response: 201 Created

```json
{
  "id": 101,
  "userId": 42,
  "platform": "WEB",
  "createdAt": "2026-12-24T10:00:00Z",
  "lastSeenAt": "2026-12-24T10:00:00Z"
}
```

Validation:

- User identity is obtained from the JWT.
- Token must not be blank.
- Platform must be WEB, ANDROID or IOS.
- Re-registering an owned token updates lastSeenAt.
- A token belonging to another user returns 409.

Errors: 400, 401, 404, 409.

### 6.3 Remove Device

DELETE /api/devices/{id}

Access: Device owner

Response: 204 No Content

The authenticated user can remove only their own device.

Errors:

- 401: Invalid or missing JWT.
- 404: Device does not exist or is not owned by the caller.

### 6.4 Create Template

POST /api/push-templates

Access: OPS

Request:

```json
{
  "name": "order-shipped",
  "title": "Order {{orderId}} shipped",
  "body": "Your order will arrive by {{eta}}",
  "linkUrl": "https://example.com/orders/{{orderId}}"
}
```

Response: 201 Created

```json
{
  "id": 1,
  "name": "order-shipped",
  "title": "Order {{orderId}} shipped",
  "body": "Your order will arrive by {{eta}}",
  "linkUrl": "https://example.com/orders/{{orderId}}",
  "createdAt": "2026-12-24T10:00:00Z",
  "updatedAt": "2026-12-24T10:00:00Z"
}
```

Validation:

- Template name must be unique and non-blank.
- Title and body are mandatory.
- Link URL is optional.
- Placeholders must follow the {{variableName}} format.
- Rendered links must use HTTPS.

Errors: 400, 401, 403, 409.

### 6.5 List Templates

GET /api/push-templates?page=0&size=20

Access: OPS

Response: 200 OK

```json
{
  "content": [
    {
      "id": 1,
      "name": "order-shipped",
      "title": "Order {{orderId}} shipped",
      "body": "Your order will arrive by {{eta}}",
      "linkUrl": "https://example.com/orders/{{orderId}}",
      "createdAt": "2026-12-24T10:00:00Z",
      "updatedAt": "2026-12-24T10:00:00Z"
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1
}
```

Only active templates are returned.

Errors: 400, 401, 403.

### 6.6 Get Template

GET /api/push-templates/{id}

Access: OPS

Response: 200 OK

Returns the template object defined in Section 6.4.

Errors: 400, 401, 403, 404.

### 6.7 Update Template

PUT /api/push-templates/{id}

Access: OPS

Request:

```json
{
  "name": "order-shipped",
  "title": "Your order {{orderId}} is on the way",
  "body": "Expected delivery by {{eta}}",
  "linkUrl": "https://example.com/orders/{{orderId}}"
}
```

Response: 200 OK

Returns the updated template object.

Existing notification snapshots remain unchanged.

Errors: 400, 401, 403, 404, 409.

### 6.8 Delete Template

DELETE /api/push-templates/{id}

Access: OPS

Response: 204 No Content

The template is soft-deleted and cannot be used
for new notifications.

Historical notifications retain their original
rendered content.

Errors: 400, 401, 403, 404.

### 6.9 Trigger Notification

POST /api/notifications

Access: SERVICE

Request:

```json
{
  "userId": 42,
  "template": "order-shipped",
  "variables": {
    "orderId": "ORD-1042",
    "eta": "Friday"
  }
}
```

Response: 202 Accepted

```json
{
  "id": 5531,
  "status": "QUEUED"
}
```

Processing rules:

- Validate that the recipient exists.
- Validate that the template exists and is active.
- Validate all required placeholders.
- Render the title, body and optional link.
- Validate rendered content length.
- Persist the notification and delivery jobs atomically.
- Return without waiting for Firebase delivery.

If the user has no registered devices, persist the
notification as FAILED and return 202 with its ID
and FAILED status.

Errors:

- 400: Invalid input or missing variables.
- 401: Missing or invalid JWT.
- 403: Insufficient permissions.
- 404: User or template not found.

### 6.10 Notification History

GET /api/notifications

Access: OPS, SUPPORT

Supported query parameters:

| Parameter | Type | Required |
|-----------|------|----------|
| userId | Long | No |
| status | String | No |
| from | Date | No |
| to | Date | No |
| page | Integer | No |
| size | Integer | No |

Example:

GET /api/notifications?userId=42&status=SENT&from=2026-12-01&to=2026-12-24&page=0&size=20

Response: 200 OK

```json
{
  "content": [
    {
      "id": 5531,
      "userId": 42,
      "templateId": 1,
      "renderedTitle": "Order ORD-1042 shipped",
      "renderedBody": "Your order will arrive by Friday",
      "renderedLink": "https://example.com/orders/ORD-1042",
      "status": "SENT",
      "attempts": 1,
      "lastError": null,
      "createdAt": "2026-12-24T10:00:00Z",
      "sentAt": "2026-12-24T10:00:02Z"
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1
}
```

Filtering rules:

- Date format is YYYY-MM-DD.
- Both date boundaries are inclusive in UTC.
- The from date must not be after the to date.
- Supported statuses are QUEUED, SENT and FAILED.
- Results are sorted newest first.
- Empty results return an empty content array.

Errors: 400, 401, 403.

### 6.11 Notification Details

GET /api/notifications/{id}

Access: OPS, SUPPORT

Response: 200 OK

```json
{
  "id": 5531,
  "userId": 42,
  "templateId": 1,
  "renderedTitle": "Order ORD-1042 shipped",
  "renderedBody": "Your order will arrive by Friday",
  "renderedLink": "https://example.com/orders/ORD-1042",
  "status": "SENT",
  "attempts": 1,
  "lastError": null,
  "createdAt": "2026-12-24T10:00:00Z",
  "sentAt": "2026-12-24T10:00:02Z",
  "deliveries": [
    {
      "deviceId": 101,
      "status": "SENT",
      "attempts": 1,
      "fcmMessageId": "projects/demo/messages/12345",
      "lastError": null
    }
  ]
}
```

Device tokens are never exposed in history responses.

Errors: 400, 401, 403, 404.

### 6.12 Send Test Notification

POST /api/notifications/test

Access: OPS

Example 1: Registered user with template

```json
{
  "userId": 42,
  "template": "order-shipped",
  "variables": {
    "orderId": "ORD-1042",
    "eta": "Friday"
  }
}
```

Example 2: Raw token with custom message

```json
{
  "token": "example-fcm-registration-token",
  "title": "Test Notification",
  "body": "Your notification system is working.",
  "linkUrl": "https://example.com"
}
```

Response: 202 Accepted

```json
{
  "id": 5532,
  "status": "QUEUED"
}
```

Validation:

- Exactly one target is required: userId or token.
- Exactly one message source is required:
  template or custom title and body.
- Both target types support both message sources.
- Template variables must satisfy all placeholders.
- Rendered content length restrictions apply.
- Test notifications follow the same delivery workflow.

Errors: 400, 401, 403, 404.

### 6.13 Dashboard Statistics

GET /api/dashboard

Access: OPS, SUPPORT

Response: 200 OK

```json
{
  "sentToday": 125,
  "failedToday": 8,
  "sentLastSevenDays": 950,
  "failedLastSevenDays": 42
}
```

Statistics are calculated using notification creation
timestamps in UTC.

The seven-day period includes today and the preceding
six calendar days.

Latest notifications are retrieved through the
notification history endpoint.

Errors: 401, 403.

### 6.14 Health Check

GET /actuator/health

Access: Public

Response: 200 OK

```json
{
  "status": "UP"
}
```

An unhealthy application returns 503 Service Unavailable
when its aggregate health status is DOWN.

Internal health details are hidden from public callers.

### 6.15 Standard Error Response

All application errors follow a consistent JSON format.

Example: Missing template variables

Response: 400 Bad Request

```json
{
  "timestamp": "2026-12-24T10:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Missing required template variables",
  "path": "/api/notifications",
  "fieldErrors": {
    "variables.orderId": "Required",
    "variables.eta": "Required"
  }
}
```

Example: Template not found

Response: 404 Not Found

```json
{
  "timestamp": "2026-12-24T10:00:00Z",
  "status": 404,
  "error": "Not Found",
  "message": "Template not found",
  "path": "/api/push-templates/999",
  "fieldErrors": {}
}
```

A global exception handler handles application exceptions.

Spring Security authentication and access-denied handlers
return the same error structure for security failures.

Stack traces, credentials, registration tokens and internal
database errors are never returned to clients.

### 6.16 HTTP Status Codes

| Code | Meaning |
|------|---------|
| 200 | Successful retrieval or update |
| 201 | Resource created |
| 202 | Notification request accepted |
| 204 | Successful deletion without response body |
| 400 | Invalid request or validation failure |
| 401 | Missing or invalid authentication |
| 403 | Insufficient authorization |
| 404 | Requested resource does not exist |
| 409 | Duplicate or conflicting resource |
| 500 | Unexpected internal server error |
| 503 | Service unavailable |