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

MySQL 8.0.46 with the InnoDB storage engine is used for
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

Active template names are unique.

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

- An active template name must be unique and non-blank.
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

## 7. End-to-End Notification Flow

### 7.1 Sequence Diagram

```mermaid
sequenceDiagram
    autonumber

    participant ES as External Service
    participant API as Notification Controller
    participant AUTH as JWT Security
    participant NS as Notification Service
    participant DB as MySQL
    participant W as Background Worker
    participant FC as FcmClient
    participant FCM as Firebase
    participant D as User Device

    ES->>AUTH: POST /api/notifications with JWT
    AUTH->>AUTH: Validate token and permissions

    alt Invalid authentication or authorization
        AUTH-->>ES: 401 or 403
    else Authorized
        AUTH->>API: Forward authenticated request
        API->>NS: Submit notification request
        NS->>DB: Fetch user and active template
        DB-->>NS: User and template details

        NS->>NS: Validate variables and render content

        alt Invalid request
            NS-->>API: Validation or resource error
            API-->>ES: 400 or 404
        else Valid request
            NS->>DB: Fetch registered devices

            alt No registered devices
                NS->>DB: Save FAILED notification
                NS-->>API: Notification ID and FAILED
                API-->>ES: 202 Accepted
            else Registered devices available
                NS->>DB: Save notification and delivery jobs atomically
                DB-->>NS: Transaction committed
                NS-->>API: Notification ID and QUEUED
                API-->>ES: 202 Accepted

                loop Process eligible delivery jobs
                    W->>DB: Claim pending delivery job
                    DB-->>W: Delivery job and rendered content
                    W->>FC: Send notification
                    FC->>FCM: Firebase Admin SDK request

                    alt FCM accepts message
                        FCM-->>FC: FCM message ID
                        FC-->>W: Successful result
                        W->>DB: Mark delivery SENT
                        FCM-->>D: Attempt device delivery
                    else Transient failure
                        FCM-->>FC: Temporary error
                        FC-->>W: Retryable failure
                        W->>DB: Schedule retry or mark FAILED
                    else Permanent failure
                        FCM-->>FC: Permanent error
                        FC-->>W: Non-retryable failure
                        W->>DB: Mark delivery FAILED
                    end

                    W->>DB: Recalculate notification status
                end
            end
        end
    end
```

### 7.2 Example Request Trace

An external order service requests a notification for
user 42 after an order has been shipped.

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

Step 1: Authentication

The security layer validates the JWT signature,
expiration, issuer and required permissions.

Step 2: Recipient validation

The system verifies that user 42 exists.

Step 3: Template retrieval

The system retrieves the active order-shipped template.

Step 4: Template rendering

The template engine substitutes the supplied variables.

Rendered title:

Order ORD-1042 shipped

Rendered body:

Your order will arrive by Friday

Rendered link:

https://example.com/orders/ORD-1042

Step 5: Device lookup

Assume the user has two registered devices:

- Device 101: WEB
- Device 102: ANDROID

Step 6: Transactional persistence

The system creates:

- One notification record with status QUEUED.
- One delivery job for device 101.
- One delivery job for device 102.

All records are committed within a single transaction.

Step 7: API response

```json
{
  "id": 5531,
  "status": "QUEUED"
}
```

Step 8: Background processing

The worker independently processes both delivery jobs.

Step 9: Firebase response

Firebase returns a message ID for each accepted
delivery request.

Step 10: Final status

If both delivery jobs succeed, notification 5531
is marked SENT and its sent_at timestamp is recorded.

Support agents can retrieve the final result using:

GET /api/notifications/5531

A SENT status represents successful acceptance by FCM.
It does not guarantee that the device displayed the
notification or that the recipient read it.

---

## 8. Asynchronous Processing and Queue Design

### 8.1 Producer-Consumer Pattern

The application uses the Producer-Consumer pattern
to separate notification submission from delivery.

| Component | Responsibility |
|-----------|----------------|
| Producer | Notification Service |
| Queue | notification_delivery table |
| Consumer | Background Worker |
| External integration | Firebase Cloud Messaging |

The producer validates requests and persists delivery
jobs.

The consumer retrieves eligible jobs and communicates
with Firebase independently of the HTTP request.

### 8.2 Queue Selection

Three approaches were considered.

| Property | In-Memory Queue | MySQL Queue | RabbitMQ |
|----------|-----------------|-------------|----------|
| Persistent storage | No | Yes | Configurable |
| Survives application restart | No | Yes | With durable configuration |
| Additional infrastructure | No | No | Yes |
| Transactional integration with MySQL | No | Yes | Requires coordination |
| Implementation complexity | Low | Moderate | Higher |
| Dedicated messaging capabilities | Limited | Limited | Strong |

MySQL is selected because it provides durable storage,
transactional consistency and sufficient functionality
for the initial workload.

A dedicated message broker can be introduced later
if delivery throughput or operational requirements
justify the additional infrastructure.

### 8.3 Job Creation

The notification service performs the following
operations within a database transaction:

1. Validate the recipient and template.
2. Render and validate notification content.
3. Retrieve the registered devices.
4. Insert the notification record.
5. Insert one delivery job per registered device.
6. Commit the transaction.

If any required database operation fails, the
transaction is rolled back.

If the recipient has no registered devices, the
notification is recorded as FAILED with an appropriate
failure reason.

### 8.4 Background Worker

A Spring Boot scheduled component periodically checks
for eligible delivery jobs.

Initial configuration:

| Property | Proposed value |
|----------|----------------|
| Polling interval | 500 milliseconds |
| Maximum jobs per polling cycle | 20 |
| Maximum delivery attempts | 3 |
| Firebase connection timeout | 3 seconds |
| Firebase read timeout | 5 seconds |

These values are configurable and will be adjusted
based on performance testing.

The worker processes individual jobs in separate
transactions to limit lock duration and isolate failures.

### 8.5 Concurrent Job Processing

Migration V8 creates a permanent singleton row in `notification_worker_lock`.
Every worker transaction acquires it before selecting a queued delivery:

```sql
SELECT id FROM notification_worker_lock WHERE id = 1 FOR UPDATE;
SELECT id, notification_id, device_id, attempts
FROM notification_delivery
WHERE status = 'QUEUED'
  AND next_retry_at <= CURRENT_TIMESTAMP(6)
ORDER BY next_retry_at ASC, id ASC
LIMIT 1 FOR UPDATE;
```

With READ COMMITTED, workers serialize the complete select/send/aggregate
transaction across instances. This avoids SKIP LOCKED, protects aggregate
status and limits throughput to one provider call at a time. Concurrent trigger
requests still persist jobs independently. This is an at-least-once delivery
design: a process crash after FCM acceptance but before database commit can
produce a duplicate. Provider idempotency or a lease-based worker with a
separate finalization protocol is future work, not a guarantee.

Run the SQL/migrations and multi-worker tests on the exact target TiDB version
before using TiDB; removal of SKIP LOCKED does not prove compatibility.

### 8.6 Transaction Boundaries

The HTTP request transaction and background delivery
transaction are independent.

Request transaction:

- Persist notification.
- Persist delivery jobs.
- Commit.
- Return HTTP 202.

Worker transaction:

- Claim an eligible delivery job.
- Retrieve its registered destination.
- Submit the message to the configured FCM client.
- Record the outcome.
- Update the parent notification status.
- Commit.

Holding a database transaction during an external
network call increases connection usage and lock duration.

This approach is selected for initial implementation
simplicity and crash recovery.

At higher throughput, the design can evolve to
short-lived claim transactions with processing leases,
lease expiration and recovery mechanisms.

### 8.7 Delivery Status Lifecycle

```mermaid
stateDiagram-v2
    [*] --> QUEUED

    QUEUED --> SENT: FCM accepts message
    QUEUED --> QUEUED: Temporary failure and retry available
    QUEUED --> FAILED: Retry limit reached
    QUEUED --> FAILED: Permanent failure
    QUEUED --> FAILED: Device removed

    SENT --> [*]
    FAILED --> [*]
```

### 8.8 Parent Notification Status

The overall notification status is calculated from
its delivery jobs.

| Condition | Overall status |
|-----------|----------------|
| No registered devices | FAILED |
| At least one pending delivery | QUEUED |
| All deliveries successful | SENT |
| All deliveries terminal with one or more failures | FAILED |

Individual delivery records preserve partial success
and failure information.

---

## 9. Retry Strategy and Failure Handling

### 9.1 Retry Policy

Temporary failures are retried using exponential
backoff with a bounded attempt count.

Maximum attempts: 3, including the initial attempt.

The proposed base delay is 10 seconds.

| Attempt | Action | Minimum delay |
|---------|--------|---------------|
| 1 | Initial delivery | Immediate |
| 2 | First retry | 10 seconds |
| 3 | Second retry | 20 seconds |

The general formula is:

delay = baseDelay × 2^(attempts - 1)

A small randomized jitter is added to reduce simultaneous
retry spikes.

Provider-specific minimum delays and Retry-After
instructions take precedence over the general schedule.

Quota-related failures use a minimum initial retry
delay of 60 seconds.

After the maximum number of attempts, the delivery
is marked FAILED.

The worker does not use Thread.sleep() for retry delays.

Instead, next_retry_at determines when a job becomes
eligible for another attempt.

### 9.2 Error Classification

| Failure | Retry | Action |
|---------|-------|--------|
| Firebase UNAVAILABLE | Yes | Schedule retry |
| Firebase INTERNAL | Yes | Schedule retry |
| Network timeout | Yes | Schedule retry |
| Temporary connection failure | Yes | Schedule retry |
| QUOTA_EXCEEDED | Yes | Apply provider-aware backoff |
| UNREGISTERED | No | Remove invalid registration |
| INVALID_ARGUMENT | No | Record invalid request failure |
| SENDER_ID_MISMATCH | No | Record configuration failure |
| Authentication configuration error | No | Record failure and alert operators |
| User not found | No | Return 404 |
| Template not found | No | Return 404 |
| Missing template variables | No | Return 400 |
| No registered devices | No | Record FAILED |
| Device removed before processing | No | Record FAILED |

An INVALID_ARGUMENT response is not sufficient by
itself to prove that a device token is invalid.

Token removal is restricted to confirmed invalid
registrations such as UNREGISTERED.

### 9.3 Example Retry Scenario

A delivery job is created for device 101.

| Time | Event | Attempts | Status |
|------|-------|----------|--------|
| 10:00:00 | Firebase unavailable | 1 | QUEUED |
| 10:00:10 | Firebase unavailable | 2 | QUEUED |
| 10:00:30 | Firebase accepts request | 3 | SENT |

This example omits jitter for clarity.

If the final attempt fails, the delivery transitions
to FAILED and the last failure reason is retained.

### 9.4 Application Crash Recovery

Pending jobs are stored in MySQL.

If the application crashes before a delivery transaction
commits, MySQL rolls back the uncommitted changes
and releases the associated locks.

The job becomes eligible for processing again after
the application restarts.

Successfully committed delivery jobs are excluded
from future polling.

### 9.5 Duplicate Delivery Considerations

The system uses at-least-once job processing.

A unique constraint on notification_id and device_id
prevents duplicate registered-device jobs for the
same notification.

Row locking prevents simultaneous processing of
the same delivery job.

However, a crash after Firebase accepts a message
and before the database transaction commits may
cause duplicate delivery during recovery.

Exactly-once delivery cannot be guaranteed across
MySQL and Firebase.

A future enhancement can include client-side
deduplication using a stable notification identifier.

### 9.6 Request Idempotency

Delivery-job deduplication and HTTP request
idempotency are separate concerns.

The initial trigger API creates a notification
for each accepted POST request.

If an external service repeats a request after a
network timeout, duplicate notifications are possible.

A future enhancement is an Idempotency-Key header
with a database uniqueness constraint scoped to
the authenticated calling service.

The original response can be returned when the
same key and request payload are received again.

### 9.7 Partial Delivery Failure

Consider a user with three registered devices.

| Device | Platform | Result |
|--------|----------|--------|
| 101 | WEB | SENT |
| 102 | ANDROID | FAILED |
| 103 | IOS | SENT |

Only eligible failed attempts for device 102
are retried.

Devices 101 and 103 are excluded from normal retries.

If device 102 exhausts its retry limit, the overall
notification is marked FAILED.

The notification details endpoint displays each
device's individual outcome.

---

## 10. Firebase Cloud Messaging Integration

### 10.1 Integration Overview

Firebase Cloud Messaging provides push notification
delivery to supported browsers and mobile devices.

The backend communicates with FCM using the
Firebase Admin SDK.

The React application uses the Firebase JavaScript
SDK and a service worker for browser registration
and message handling.

### 10.2 Integration Abstraction

The application defines an FcmClient interface
to isolate Firebase-specific implementation details.

```mermaid
classDiagram
    class FcmClient {
        <<interface>>
        +send(token, message) DeliveryResult
    }

    class MockFcmClient {
        +send(token, message) DeliveryResult
    }

    class FirebaseFcmClient {
        +send(token, message) DeliveryResult
    }

    class NotificationWorker {
        +processPendingJobs()
    }

    FcmClient <|.. MockFcmClient
    FcmClient <|.. FirebaseFcmClient
    NotificationWorker --> FcmClient
```

The integration returns a structured result containing:

- Success or failure.
- Firebase message ID when successful.
- Sanitized error code and message when unsuccessful.
- Retryability classification.

### 10.3 Mock FCM Client

The mock implementation supports local development
and automated tests without requiring Firebase credentials.

It provides deterministic simulation of:

- Successful delivery.
- Temporary provider failure.
- Permanent delivery failure.
- Invalid registration tokens.
- Slow provider responses.

Mock delivery IDs are clearly distinguishable from
real Firebase message IDs.

### 10.4 Real Firebase Client

The real implementation uses:

- Firebase Admin SDK.
- Firebase service account credentials.
- Firebase Messaging APIs.
- Configured connection and read timeouts.

Credentials are loaded from an external configuration
source.

The service account JSON file is excluded from
version control.

### 10.5 Browser Registration Flow

```mermaid
sequenceDiagram
    participant U as User
    participant R as React Application
    participant B as Browser
    participant F as Firebase JS SDK
    participant API as Spring Boot API
    participant DB as MySQL

    U->>R: Enable notifications
    R->>B: Request notification permission

    alt Permission granted
        B-->>R: Granted
        R->>B: Register service worker
        R->>F: Request FCM token with VAPID public key
        F-->>R: Registration token
        R->>API: POST /api/devices with JWT
        API->>DB: Save or refresh registration
        DB-->>API: Device ID
        API-->>R: 201 Created
        R-->>U: Browser registered successfully
    else Permission denied
        B-->>R: Denied
        R-->>U: Display permission guidance
    end
```

### 10.6 Foreground and Background Notifications

Foreground notifications are handled using the
Firebase JavaScript SDK onMessage listener.

Background notifications are handled through the
registered messaging service worker.

Only one display mechanism is used for each
background notification to avoid duplicate pop-ups.

Notification links must be validated before navigation.

### 10.7 Device Token Lifecycle

FCM registration tokens may change when users:

- Reinstall an application.
- Clear browser storage.
- Change devices.
- Revoke notification permissions.
- Receive a refreshed registration token.

The application refreshes registrations when appropriate.

Repeated registration updates last_seen_at.

When a token is confirmed as UNREGISTERED, the
associated device registration is removed.

Users can remove their own registrations.

The frontend attempts to unregister the browser
during logout to reduce the risk of notifications
reaching a subsequent user on a shared device.

---

## 11. Security Design

### 11.1 Authentication

The backend uses Spring Security with JWT-based
authentication.

All backend endpoints require authentication except:

GET /actuator/health

The application operates as an OAuth 2.0 resource
server and validates tokens issued by a trusted issuer.

JWT validation includes:

- Cryptographic signature.
- Expiration time.
- Issuer.
- Intended audience.
- Required identity claims.
- Authorized roles.

Local development uses a controlled development
token issuer or token-generation utility.

Production and staging verify Firebase ID tokens, map the verified Firebase UID to app_user.firebase_uid, and derive roles from the DB. Machine authentication requires an explicitly configured independent issuer, audience, subject and SERVICE application account. Without it, production service-trigger requests are unavailable.

No unauthenticated token-generation endpoint is
exposed by the notification backend.

### 11.2 Authorization

Role-based access control is selected as the
project stretch requirement.

| Role | Permissions |
|------|-------------|
| USER | Register and remove own devices |
| OPS | Manage templates and send test notifications |
| OPS | View dashboard and notification history |
| SUPPORT | View dashboard and notification history |
| SERVICE | Trigger notifications |
| Public | Access health endpoint |

Device ownership is enforced using the authenticated
user identity.

A client cannot override device ownership by supplying
another user's ID in the registration request.

### 11.3 JWT Request Flow

```mermaid
flowchart TD
    A[Incoming Request] --> B{Public health endpoint?}

    B -->|Yes| C[Return Health Status]
    B -->|No| D{Bearer Token Present?}

    D -->|No| E[401 Unauthorized]
    D -->|Yes| F[Validate JWT]

    F --> G{Valid Token?}

    G -->|No| E
    G -->|Yes| H{Required Permission?}

    H -->|No| I[403 Forbidden]
    H -->|Yes| J[Execute Controller]
```

### 11.4 Credential Management

Sensitive values are provided through environment
variables or managed secret stores.

Examples:

- Database password.
- JWT signing material or verification configuration.
- Firebase service account credentials.
- Production deployment credentials.

The following files are excluded from Git:

- .env files containing secrets.
- Firebase service account JSON.
- Private keys.
- Local credential files.

A safe .env.example file documents required
configuration names without real secret values.

Firebase web configuration and the VAPID public key
are distinct from Firebase Admin private credentials.

Private service-account credentials must never be
exposed to the frontend.

### 11.5 Input Validation

Bean Validation and business-layer validation are
used to enforce request constraints.

Validation includes:

- Mandatory fields.
- Positive recipient IDs.
- Supported device platforms.
- Valid template placeholder syntax.
- Required template variables.
- Rendered title and body limits.
- HTTPS notification links.
- Valid pagination limits.
- Valid date ranges.
- Valid notification statuses.
- Mutually exclusive test notification targets.
- Mutually exclusive test message sources.

### 11.6 Application Security Controls

- Use parameterized database queries.
- Avoid exposing database entities directly.
- Use DTOs for request and response contracts.
- Restrict CORS to approved frontend origins.
- Use HTTPS in deployed environments.
- Use stateless Bearer-token authentication.
- Avoid including sensitive tokens in logs.
- Do not expose stack traces to API consumers.
- Escape untrusted content in frontend rendering.
- Restrict access to operational endpoints.
- Apply production rate limits to notification APIs.

### 11.7 CSRF Considerations

The REST API uses stateless JWT authentication
through the Authorization header.

CSRF protection may be disabled for this API
when authentication does not rely on automatically
submitted browser cookies.

If cookie-based authentication is introduced later,
the CSRF strategy must be reassessed.

### 11.8 Error Handling

Application exceptions are handled centrally using
@RestControllerAdvice and @ExceptionHandler.

Authentication and authorization failures are
handled through Spring Security handlers.

All handlers follow the same JSON error contract.

| Exception category | HTTP status |
|--------------------|-------------|
| Request validation failure | 400 |
| Invalid authentication | 401 |
| Access denied | 403 |
| Resource not found | 404 |
| Duplicate resource | 409 |
| Unexpected server failure | 500 |

Firebase delivery failures are recorded in notification
history because delivery occurs asynchronously after
the trigger request is accepted.

---

## 12. Scalability and Performance

### 12.1 Expected Workload

The following figures are design assumptions for
capacity planning and performance testing.

They are not measured production traffic figures.

| Metric | Assumed workload |
|--------|------------------|
| Registered users | 10,000 |
| Average devices per user | 2 |
| Registered devices | 20,000 |
| Notifications per day | 10,000 |
| Delivery jobs per day | 20,000 |
| Peak notification requests | 20 requests/second |
| Historical notifications | 100,000+ |
| Seed data duration | 90 days |

At an average of two devices per recipient,
20 notification requests per second can produce
approximately 40 delivery jobs per second.

The system must account for device fan-out when
estimating worker capacity.

### 12.2 Performance Targets

The following are proposed local performance targets
to validate through testing.

| Operation | Target p95 latency |
|-----------|--------------------|
| Trigger notification | Under 300 ms |
| Retrieve notification history | Under 500 ms |
| Retrieve notification details | Under 300 ms |
| Retrieve dashboard statistics | Under 500 ms |
| Retrieve templates | Under 300 ms |

These targets exclude real Firebase delivery latency
from the HTTP trigger response.

Actual results will be documented after measurement
with the seeded database.

### 12.3 Database Performance

The database is optimized using:

- Composite indexes aligned with query patterns.
- Indexed foreign keys.
- Database-level pagination.
- Bounded page sizes.
- Selective column retrieval.
- Connection pooling through HikariCP.
- Query plan analysis using EXPLAIN ANALYZE.
- Avoidance of unnecessary entity loading.
- Avoidance of N+1 queries.

History list requests retrieve notification summaries.

Individual delivery records are retrieved when the
notification details endpoint is requested.

### 12.4 History Filtering

The application supports combinations of:

- User ID.
- Notification status.
- Start date.
- End date.
- Pagination.

Example query:

```sql
SELECT
    id,
    user_id,
    rendered_title,
    rendered_body,
    status,
    attempts,
    created_at
FROM notification
WHERE user_id = 42
  AND status = 'SENT'
  AND created_at >= '2026-12-01 00:00:00'
  AND created_at < '2027-01-01 00:00:00'
ORDER BY created_at DESC, id DESC
LIMIT 20 OFFSET 0;
```

The exclusive upper timestamp boundary ensures that
all records from the selected final date are included.

Date functions are avoided on indexed timestamp columns
in filtering conditions to preserve index usability.

### 12.5 Pagination Strategy

The initial implementation uses page-number-based
pagination to support straightforward frontend navigation.

Page sizes are limited to prevent excessive database
and network usage.

For large datasets, deep OFFSET queries become
increasingly expensive.

Cursor-based pagination using created_at and id
can be introduced if query measurements justify it.

Example cursor condition:

```sql
WHERE created_at < :lastCreatedAt
   OR (
       created_at = :lastCreatedAt
       AND id < :lastId
   )
ORDER BY created_at DESC, id DESC
LIMIT 20;
```

### 12.6 Worker Capacity

Worker throughput depends on provider response time,
available database connections and concurrency.

For example, if one delivery takes 250 milliseconds,
a sequential worker can process approximately four
deliveries per second before additional overhead.

A sustained workload of 40 delivery jobs per second
would require at least ten concurrent delivery operations
under those assumptions, with additional capacity
for retries and traffic spikes.

The initial sequential worker is suitable for local
demonstration and low-volume processing.

Higher sustained workloads require bounded worker
concurrency, additional worker instances or a dedicated
message broker.

Database connection pool capacity must be reserved
for incoming API requests.

### 12.7 Horizontal Scaling

```mermaid
flowchart TD
    CLIENT[Clients] --> LB[Load Balancer]

    LB --> API1[Application Instance 1]
    LB --> API2[Application Instance 2]

    API1 --> DB[(MySQL)]
    API2 --> DB

    W1[Worker Instance 1] --> DB
    W2[Worker Instance 2] --> DB

    W1 --> FCM[Firebase Cloud Messaging]
    W2 --> FCM
```

The API remains stateless so additional instances
can be deployed behind a load balancer.

The initial deployment runs workers inside application
instances.

At higher scale, worker execution can be separated
from API instances to allow independent resource
allocation and scaling.

### 12.8 Future Scaling Improvements

- Dedicated message broker.
- Transactional outbox for broker publication.
- Independent worker deployment.
- Bounded concurrent delivery processing.
- Cursor-based history pagination.
- Read replicas for history queries.
- Dashboard aggregation or caching.
- Historical data archival.
- Per-service rate limiting.
- Queue lag monitoring.

---

## 13. Application Architecture and Design Patterns

### 13.1 Layered Architecture

```mermaid
flowchart TD
    A[REST Controller] --> B[Service]
    B --> C[Repository]
    C --> D[(MySQL)]

    B --> E[Template Renderer]
    B --> F[Business Validators]

    G[Background Worker] --> B
    G --> H[FcmClient Interface]

    H --> I[Mock Client]
    H --> J[Firebase Adapter]
```

### 13.2 Layer Responsibilities

| Layer | Responsibility |
|-------|----------------|
| Controller | HTTP request and response handling |
| DTO | Request and response representation |
| Service | Business logic and transaction management |
| Repository | Database access |
| Entity | Persistence model |
| Mapper | Entity and DTO conversion |
| Security | Authentication and authorization |
| Worker | Background delivery processing |
| Integration | External Firebase communication |
| Exception Handler | Consistent error responses |
| Configuration | Environment and framework configuration |

### 13.3 Proposed Backend Package Structure

```text
com.growfin.pushnotification
|
|-- config
|-- security
|-- controller
|-- dto
|   |-- request
|   |-- response
|-- entity
|-- repository
|-- service
|-- mapper
|-- exception
|-- integration
|   |-- fcm
|-- worker
|-- validation
|-- enums
|-- PushNotificationSystemApplication.java
```

### 13.4 Strategy Pattern

The FcmClient interface supports interchangeable
notification delivery implementations.

The selected strategy is determined by configuration.

Implementations:

- MockFcmClient.
- FirebaseFcmClient.

This allows business logic to be tested independently
from Firebase.

### 13.5 Adapter Pattern

The Firebase client adapts the Firebase Admin SDK
to the application's FcmClient contract.

Firebase-specific exceptions and response types are
converted to application-level delivery results.

This reduces coupling to the external SDK.

### 13.6 Producer-Consumer Pattern

The notification service produces delivery jobs.

The background worker consumes jobs independently.

This separates request latency from external provider
latency and supports retry processing.

### 13.7 DTO Pattern

Request and response DTOs define the external API
contract.

Entities remain internal to the persistence layer.

Benefits include:

- Input validation.
- Controlled serialization.
- Prevention of sensitive field exposure.
- Reduced coupling between database and API models.
- Independent API evolution.

### 13.8 Repository Pattern

Spring Data JPA repositories encapsulate persistence
operations.

Custom queries are used for history filtering,
dashboard aggregation and job locking where required.

### 13.9 Dependency Injection

Spring manages application components and their
dependencies through constructor injection.

This improves testability and allows external
integrations to be replaced with controlled test
implementations.

---

## 14. Frontend Design

### 14.1 Technology

The frontend uses React, TypeScript and Vite.

Reusable components and CSS Modules support consistent
styling and maintainable user interfaces.

All backend communication passes through a centralized
API module.

### 14.2 Dashboard

The dashboard displays:

- Notifications sent today.
- Notifications failed today.
- Notifications sent during the last seven days.
- Notifications failed during the last seven days.
- Latest notifications.
- Status indicators.
- Browser notification registration controls.

Data sources:

- GET /api/dashboard
- GET /api/notifications
- POST /api/devices
- DELETE /api/devices/{id}

### 14.3 Template Editor

The template editor supports:

- Paginated template listing.
- Template creation.
- Template editing.
- Template deletion.
- Placeholder insertion.
- Sample variable values.
- Live notification preview.
- Rendered character counters.
- Validation feedback.

The preview resembles a mobile notification and
updates when the user changes the template or sample
variable values.

### 14.4 Send Test Notification

The test notification screen supports:

- Registered user selection by ID.
- Raw FCM registration token input.
- Existing template selection.
- Custom title and body.
- Optional notification link.
- Dynamic template variable inputs.
- Submission status.
- Delivery result and failure reason.

After receiving HTTP 202, the frontend polls the
notification details endpoint until the notification
reaches a terminal state or the polling timeout
is reached.

A polling timeout does not change the backend
notification status.

### 14.5 Notification History

The history screen supports:

- User ID filtering.
- Status filtering.
- Date range filtering.
- Pagination.
- Newest-first sorting.
- Rendered notification details.
- Delivery attempts.
- Individual device delivery results.
- Firebase message IDs.
- Failure reasons.

### 14.6 Common UI Requirements

Every screen supports:

- Loading states.
- Empty states.
- Error states.
- Responsive layouts.
- Accessible form labels.
- Keyboard navigation.
- Visible validation feedback.
- Consistent status indicators.
- Disabled submission controls while processing.

### 14.7 Proposed Frontend Structure

```text
frontend/
|-- public/
|   |-- firebase-messaging-sw.js
|-- src/
|   |-- api/
|   |-- components/
|   |-- pages/
|   |-- hooks/
|   |-- types/
|   |-- services/
|   |-- styles/
|   |-- utils/
|   |-- App.tsx
|   |-- main.tsx
|-- tests/
|-- package.json
|-- vite.config.ts
|-- playwright.config.ts
```

---

## 15. Testing Strategy

### 15.1 Testing Objectives

The testing strategy validates correctness, reliability,
security and failure handling.

| Requirement | Target |
|-------------|--------|
| Backend line coverage | At least 80% |
| Service-layer mutation score | At least 60% |
| API integration coverage | Every endpoint |
| End-to-end stability | Three consecutive successful runs |
| Seed data | At least 100,000 notification records |

### 15.2 Unit Testing

Tools:

- JUnit.
- Mockito.
- AssertJ.

Unit tests cover business logic independently of
external systems.

Test scenarios:

- Template rendering.
- Missing variables.
- Repeated placeholders.
- Invalid placeholder syntax.
- Title boundary of 65 characters.
- Body boundary of 240 characters.
- Missing recipients.
- No registered devices.
- Duplicate device registration.
- Delivery status aggregation.
- Retry scheduling.
- Retry exhaustion.
- Permanent Firebase failures.
- Invalid-token cleanup.
- Test notification target validation.

### 15.3 Integration Testing

Tools:

- Spring Boot Test.
- MockMvc.
- Dedicated MySQL test database.
- Mock FCM implementation.

Integration tests verify:

- HTTP request and response contracts.
- Serialization and deserialization.
- Database persistence.
- Transaction rollback.
- JWT authentication.
- Role-based authorization.
- Device ownership.
- Template CRUD operations.
- Notification submission.
- History filtering.
- Pagination.
- Date boundary handling.
- Dashboard aggregation.
- Background delivery processing.
- Error response consistency.
- Concurrent job claiming.

Every API includes successful and applicable failure
scenarios.

The integration test database is isolated from
development and production databases.

### 15.4 Backend Code Coverage

JaCoCo measures backend line coverage.

The Maven verification lifecycle generates a coverage
report and enforces a minimum line coverage threshold
of 80%.

The CI pipeline fails if coverage is below the
required threshold.

### 15.5 Mutation Testing

PIT mutation testing evaluates the effectiveness
of service-layer tests.

Example original condition:

```java
if (attempts >= 3) {
    markFailed();
}
```

Example mutation:

```java
if (attempts > 3) {
    markFailed();
}
```

A correct test must detect the changed boundary
behavior.

The minimum service-layer mutation score is 60%.

Surviving mutations are reviewed to identify missing
assertions and weaknesses in test coverage.

### 15.6 End-to-End Testing

Playwright tests the frontend against the running
backend and MySQL database.

#### Scenario 1: Create and Send a Notification

1. Authenticate as an OPS user.
2. Create a notification template.
3. Enter sample variables.
4. Verify the notification preview.
5. Send a test notification to a registered fixture user.
6. Wait for the final delivery result.
7. Open notification history.
8. Verify the rendered content and status.

#### Scenario 2: History Filters

1. Open notification history.
2. Filter by user ID.
3. Filter by status.
4. Select a date range.
5. Verify matching records.
6. Navigate between pages.
7. Clear the filters.

#### Scenario 3: Failed Delivery

1. Use a controlled failing mock token.
2. Submit a test notification.
3. Wait for retry completion.
4. Verify FAILED status.
5. Verify the failure reason.
6. Verify the number of attempts.

#### Scenario 4: Validation

1. Submit a template with missing fields.
2. Verify validation feedback.
3. Submit a notification with missing variables.
4. Verify the specific missing variable names.
5. Submit an oversized rendered notification.
6. Verify the validation response.

### 15.7 E2E Reliability

- Use stable and accessible locators.
- Use Playwright auto-waiting.
- Use retrying assertions.
- Avoid fixed sleeps.
- Create isolated test data.
- Use unique identifiers for test-created records.
- Capture screenshots and traces on failure.
- Run the required scenarios three consecutive times.
- Do not use automatic retries to conceal flaky tests.

### 15.8 Real Firebase Verification

Automated tests use a mock integration for deterministic
behavior.

A separate manual acceptance test verifies real
Firebase delivery.

1. Configure a Firebase project.
2. Configure backend service account credentials.
3. Configure the frontend Firebase application.
4. Grant browser notification permission.
5. Register the browser's FCM token.
6. Submit a notification.
7. Verify the browser notification appears.
8. Verify the Firebase message ID in history.
9. Verify foreground and background behavior.

Successful mock tests do not replace this acceptance test.

---

## 16. Seed Data and Performance Verification

### 16.1 Seed Data Requirements

The repository includes a repeatable seed script
for development and demonstration.

The script creates:

- Multiple application users.
- Sample notification templates.
- At least 100,000 notification records.
- Historical delivery records.
- Both SENT and FAILED outcomes.
- Records distributed across the preceding 90 days.
- Realistic failure reasons and attempt counts.

All seeded users and notification data are synthetic.

The seed script must not send real Firebase messages.

### 16.2 Seed Script Location

```text
scripts/
|-- seed.sql
```

The script is intended for development and
demonstration databases.

It is designed to avoid duplicate seed records
when executed repeatedly.

### 16.3 Performance Verification

The following queries are evaluated against
the seeded database:

1. Latest notifications.
2. Notifications for a specific user.
3. Notifications filtered by status.
4. Notifications within a date range.
5. Combined user, status and date filters.
6. Dashboard statistics.
7. Eligible background jobs.

EXPLAIN ANALYZE is used to inspect:

- Selected indexes.
- Actual execution time.
- Number of rows examined.
- Sorting operations.
- Full table scans.

Measured results and any required index changes
will be documented before the project review.

---

## 17. Environment Configuration

### 17.1 Spring Profiles

The application supports three main deployment
profiles and a separate test profile.

| Profile | Purpose | Integration |
|---------|---------|-------------|
| dev | Local development | Mock or explicitly enabled Firebase |
| test | Automated testing | Mock |
| staging | Pre-production validation | Dedicated staging Firebase project |
| prod | Production deployment | Real Firebase |

### 17.2 Configuration Files

```text
src/main/resources/
|-- application.properties
|-- application-dev.properties
|-- application-staging.properties
|-- application-prod.properties

src/test/resources/
|-- application-test.properties
```

Shared configuration is defined in
application.properties.

Environment-specific settings are provided through
profile-specific configuration files and environment
variables.

### 17.3 Environment Variables

| Variable | Purpose |
|----------|---------|
| SPRING_PROFILES_ACTIVE | Active Spring profile |
| DB_URL | MySQL connection URL |
| DB_USERNAME | Database username |
| DB_PASSWORD | Database password |
| JWT_ISSUER_URI | Trusted JWT issuer |
| JWT_AUDIENCE | Expected JWT audience |
| FCM_MODE | Mock or real integration |
| GOOGLE_APPLICATION_CREDENTIALS | Firebase credential file location |
| WORKER_POLL_INTERVAL_MS | Background polling interval |
| MAX_DELIVERY_ATTEMPTS | Maximum delivery attempts |
| RETRY_BASE_DELAY_SECONDS | Initial retry delay |
| ALLOWED_ORIGINS | Approved frontend origins |

Missing required production credentials cause startup
failure instead of silently switching to mock delivery.

---

## 18. Docker and Local Deployment

### 18.1 Container Architecture

Docker Compose provides a reproducible local environment.

```mermaid
flowchart TD
    B[Browser] --> FE[React Frontend and Nginx]

    subgraph DC[Docker Compose]
        FE -->|API requests| BE[Spring Boot Backend]
        BE --> DB[(MySQL 8.0.46)]
        BE --> MOCK[Mock FCM Implementation]
    end

    BE -->|Real mode| FCM[Firebase Cloud Messaging]
    DB --> VOL[(Persistent Docker Volume)]
```

The mock FCM implementation runs inside the backend
application and does not require a separate container.

### 18.2 Services

| Service | Purpose | Proposed local port |
|---------|---------|---------------------|
| frontend | React application served by Nginx | 3000 |
| backend | Spring Boot REST API | 8081 |
| mysql | MySQL database | 3306 internally only |

MySQL is not published to the host. The API and frontend are bound to loopback for local use.

### 18.3 Startup Sequence

1. Start the MySQL container.
2. Wait for MySQL health checks to pass.
3. Start the Spring Boot application.
4. Apply database migrations using Flyway.
5. Verify backend health.
6. Start the frontend.
7. Load seed data for the demonstration environment.

### 18.4 Persistence

MySQL data is stored in a named Docker volume.

Restarting application containers does not remove
database records.

Development credentials are supplied through a
local environment file excluded from Git.

### 18.5 Proposed Startup Command

```bash
python scripts/setup-local.py
docker compose up --build --wait
python scripts/seed-local.py
```

The final README documents configuration, startup,
seed execution, authentication and troubleshooting.

---

## 19. CI/CD Pipeline

### 19.1 CI/CD Platform

GitHub Actions is the selected CI/CD platform.

The updated capstone requirement, as communicated by the project owner, uses GitHub Actions for CI/CD. The pipeline is considered verified only after an actual successful run.

The workflow covers backend builds, frontend builds,
integration tests, coverage gates, mutation testing,
end-to-end testing and deployment preparation.

### 19.2 Pipeline Triggers

- Pull requests targeting main.
- Pushes to main.
- Manual workflow execution.
- Approved deployment workflows.

### 19.3 Pipeline Architecture

```mermaid
flowchart TD
    A[Push or Pull Request] --> B[Checkout Repository]

    B --> C[Set Up Java 25]
    B --> D[Set Up Node.js 22]

    C --> E[Start MySQL Test Database]
    E --> F[Backend Build and Tests]
    F --> G[JaCoCo Coverage Gate]
    G --> H[PIT Mutation Testing]

    D --> I[Install Frontend Dependencies]
    I --> J[Frontend Build and Checks]

    H --> K[Start Test Environment]
    J --> K

    K --> L[Playwright E2E Run 1]
    L --> M[Playwright E2E Run 2]
    M --> N[Playwright E2E Run 3]

    N --> O[Publish Test Reports]
    O --> P{Successful main branch build?}

    P -->|Yes| Q[Build Versioned Docker Images]
    P -->|No| R[Complete PR Validation]

    Q --> S[Deployment Approval]
    S --> T[Deploy and Verify Health]
```

### 19.4 Backend Pipeline

1. Check out the repository.
2. Configure Eclipse Temurin Java 25.
3. Restore Maven dependency cache.
4. Start an isolated MySQL test service.
5. Compile backend source code.
6. Execute unit and integration tests.
7. Generate JaCoCo reports.
8. Enforce 80% line coverage.
9. Execute PIT mutation testing.
10. Enforce 60% service-layer mutation score.
11. Package the executable application.

### 19.5 Frontend Pipeline

1. Configure Node.js 22.
2. Install dependencies using npm ci.
3. Execute TypeScript checks.
4. Execute linting checks.
5. Build the production frontend.
6. Start the frontend test environment.
7. Execute Playwright tests against the backend.

### 19.6 End-to-End Pipeline

All required Playwright tests must pass three
consecutive times using isolated test data.

The CI environment uses a mock Firebase implementation
to avoid sending external notifications.

### 19.7 CI Artifacts

GitHub Actions publishes:

- Backend test reports.
- JaCoCo coverage reports.
- PIT mutation reports.
- Playwright HTML reports.
- Failure screenshots.
- Failure traces.
- Build artifacts when applicable.

Diagnostic reports are uploaded even when a test
stage fails, where available.

### 19.8 Quality Gates

A pull request is considered ready for merge when:

- Backend compilation succeeds.
- Frontend compilation succeeds.
- Unit tests pass.
- Integration tests pass.
- Line coverage meets the required threshold.
- Mutation score meets the required threshold.
- Required E2E scenarios pass three consecutive times.
- No unresolved critical security issues remain.

### 19.9 Continuous Delivery

Successful main branch builds produce versioned
application artifacts.

Production deployment requires an approved environment
and configured deployment credentials.

Deployment credentials are supplied through GitHub
environment secrets or short-lived cloud credentials.

Actual AWS deployment is dependent on available
infrastructure and authorization.

The required AWS deployment plan is documented
separately.

---

## 20. AWS Deployment Plan

### 20.1 Proposed AWS Architecture

```mermaid
flowchart TD
    USER[Browser] --> CF[Amazon CloudFront]
    CF --> S3[Private S3 Frontend Bucket]

    USER --> ALB[Application Load Balancer]

    subgraph VPC[AWS VPC]
        ALB --> ECS[Amazon ECS Fargate]
        ECS --> RDS[(Amazon RDS MySQL)]
        ECS --> SM[AWS Secrets Manager]
        ECS --> CW[Amazon CloudWatch]
    end

    ECR[Amazon ECR] --> ECS
    ECS -->|Outbound HTTPS| FCM[Firebase Cloud Messaging]

    GH[GitHub Actions] --> ECR
    GH --> S3
```

### 20.2 AWS Services

| AWS Service | Responsibility |
|-------------|----------------|
| Amazon S3 | Store compiled React application |
| Amazon CloudFront | HTTPS frontend delivery and caching |
| Amazon ECR | Store backend Docker images |
| Amazon ECS Fargate | Run containerized Spring Boot application |
| Amazon RDS for MySQL | Managed relational database |
| Application Load Balancer | Route API traffic and perform health checks |
| AWS Secrets Manager | Store sensitive configuration |
| Amazon CloudWatch | Logs, metrics and alarms |
| AWS IAM | Least-privilege access control |
| AWS Certificate Manager | TLS certificates |
| Amazon VPC | Network isolation |

### 20.3 Network Design

- The Application Load Balancer receives HTTPS traffic.
- Backend containers run in private subnets.
- MySQL runs in private database subnets.
- Database access is restricted to backend security groups.
- Outbound HTTPS access is provided for Firebase.
- S3 frontend assets are accessed through CloudFront.
- Backend credentials are restricted using IAM permissions.

### 20.4 Deployment Steps

1. Provision networking and security groups.
2. Create the managed MySQL database.
3. Configure application secrets.
4. Create the ECR repository.
5. Build and test the backend Docker image.
6. Tag the image with the Git commit SHA.
7. Push the image to ECR.
8. Apply reviewed, backward-compatible database migrations.
9. Register a new ECS task definition.
10. Deploy the updated ECS service.
11. Build the React application.
12. Upload frontend assets to S3.
13. Invalidate affected CloudFront cache entries.
14. Verify the application health endpoint.
15. Execute smoke tests.
16. Monitor application errors and delivery metrics.

### 20.5 Rollback Strategy

Backend rollback:

- Retain previous Docker image versions.
- Retain previous ECS task definitions.
- Redeploy the last known healthy task definition.
- Verify application health.
- Execute smoke tests.

Frontend rollback:

- Retain versioned frontend build artifacts.
- Restore the previous frontend release.
- Invalidate affected CloudFront cache entries.

Database rollback:

- Enable automated backups and point-in-time recovery.
- Take a snapshot before high-risk schema changes.
- Prefer backward-compatible migrations.
- Use corrective migrations when possible.
- Restore a database snapshot only after assessing
  potential data loss and recovery requirements.

### 20.6 Deployment Verification

After deployment, verify:

- GET /actuator/health returns UP.
- JWT authentication operates correctly.
- Database connectivity is healthy.
- Template operations succeed.
- Notification submission returns HTTP 202.
- Background workers process queued jobs.
- Notification history is accessible.
- Controlled Firebase delivery succeeds.
- Application logs contain no critical errors.

The AWS architecture is a proposed production
deployment plan. The capstone demonstration runs
locally using Docker Compose.

---

## 21. Monitoring and Observability

### 21.1 Application Health

Spring Boot Actuator provides the public health
endpoint:

GET /actuator/health

Detailed operational information is restricted
to authorized environments.

### 21.2 Logging

Structured logs include:

- Timestamp.
- Log level.
- Correlation ID.
- Notification ID.
- Delivery job ID.
- Attempt number.
- Delivery outcome.
- Sanitized error code.
- Processing duration.

Sensitive values are excluded from logs:

- JWTs.
- FCM registration tokens.
- Database passwords.
- Firebase private credentials.
- Sensitive message content.

### 21.3 Proposed Operational Metrics

| Metric | Purpose |
|--------|---------|
| Notification request count | Incoming workload |
| Successful delivery count | Provider acceptance |
| Failed delivery count | Delivery failures |
| Queue depth | Pending workload |
| Oldest queued job age | Processing delay |
| Retry count | Provider instability |
| API response latency | Application responsiveness |
| Firebase response latency | External provider performance |
| Database connection usage | Pool saturation |

### 21.4 Proposed Alerts

- Application health failure.
- Increasing queue depth.
- Excessive age of pending jobs.
- Elevated Firebase failure rate.
- Database connection exhaustion.
- Repeated authentication configuration failures.

---

## 22. Git Branching and Development Workflow

### 22.1 Branching Strategy

The project follows a feature-branch workflow.

The main branch contains reviewed and integrated
project changes.

Each logical change is developed on a separate branch.

| Branch prefix | Purpose |
|---------------|---------|
| feature/ | New functionality |
| fix/ | Bug fixes |
| docs/ | Documentation |
| test/ | Automated testing |
| ci/ | CI/CD workflows |
| chore/ | Project configuration and maintenance |
| refactor/ | Internal code improvements |

### 22.2 Development Workflow

```mermaid
flowchart TD
    A[Update main] --> B[Create Feature Branch]
    B --> C[Implement Change]
    C --> D[Run Local Tests]
    D --> E[Commit Changes]
    E --> F[Push Branch]
    F --> G[Create Pull Request]
    G --> H[GitHub Actions Checks]
    H --> I{Checks Passed?}
    I -->|No| C
    I -->|Yes| J[Review Changes]
    J --> K[Merge into main]
    K --> L[Delete Merged Branch]
```

### 22.3 Commit Convention

The project follows Conventional Commits.

Examples:

- feat: implement device registration API
- fix: prevent duplicate device registrations
- docs: document notification retry strategy
- test: verify template rendering boundaries
- ci: configure backend quality checks
- chore: configure MySQL development environment

### 22.4 Pull Request Standards

Each pull request includes:

- Purpose of the change.
- Summary of implementation.
- Testing performed.
- Relevant screenshots when applicable.
- Database changes when applicable.
- Known limitations.
- Updated documentation where required.

---

## 23. Technology Choices and Trade-offs

### 23.1 Technology Stack

| Technology | Reason for selection |
|------------|----------------------|
| Java 25 LTS | Existing development environment and long-term support |
| Spring Boot | REST API development and dependency injection |
| Maven Wrapper | Reproducible backend builds |
| Spring Data JPA | Relational persistence and repositories |
| Hibernate | Object-relational mapping |
| MySQL 8.0.46 | Transactional persistence and durable job processing |
| Flyway | Version-controlled schema migrations |
| Spring Security | Authentication and authorization |
| JWT | Stateless API authentication |
| Firebase Cloud Messaging | Required push notification integration |
| React | Component-based frontend development |
| TypeScript | Compile-time type checking |
| Vite | Frontend development and production builds |
| Docker Compose | Reproducible local environment |
| GitHub Actions | Repository-integrated CI/CD |
| JUnit | Backend testing |
| Mockito | Controlled dependency simulation |
| JaCoCo | Backend code coverage |
| PIT | Mutation testing |
| Playwright | End-to-end browser testing |

### 23.2 MySQL vs RabbitMQ

MySQL reduces initial operational complexity and
allows notification records and delivery jobs to
be created atomically.

Trade-off:

Database polling introduces additional query load.
High delivery throughput may eventually require a
dedicated messaging system.

### 23.3 Modular Monolith vs Microservices

A modular monolith simplifies deployment, testing,
debugging and transaction management.

Trade-off:

Independent scaling of individual modules requires
additional architectural changes.

### 23.4 Synchronous vs Asynchronous Delivery

Asynchronous delivery keeps external provider latency
outside the notification request path.

Trade-off:

Clients must retrieve final results separately,
and the system must manage job state, retries and
eventual consistency.

### 23.5 Soft Delete vs Hard Delete

Soft deletion preserves historical template references.

Trade-off:

Queries must exclude deleted templates, and template
name reuse requires a defined policy.

V9 uses a generated active_name column and unique index to enforce uniqueness only for active templates. Deleted rows keep their original names and IDs.

### 23.6 Rendered Snapshots vs Dynamic Rendering

Storing rendered content preserves notification history
when templates are edited.

Trade-off:

Additional database storage is required.

Rendering before persistence also allows immediate
validation of rendered content and missing variables.

### 23.7 Per-Device Delivery vs Single Delivery Record

Individual device jobs support targeted retries,
accurate delivery tracking and partial failure reporting.

Trade-off:

Additional database rows and status aggregation
logic are required.

### 23.8 JWT vs Server-Side Sessions

JWT enables stateless authentication across multiple
application instances.

Trade-off:

Immediate revocation is more complex, and token
expiration, issuer validation and key rotation must
be managed carefully.

### 23.9 GitHub Actions

GitHub Actions supports repository-integrated workflows,
pull request checks and hosted build runners.

Trade-off:

GitHub Actions is the sole CI/CD pipeline for the updated capstone requirement. Validate it using actual pull request checks and published reports.

The workflows implement the required build,
testing, coverage and mutation checks.

---

## 24. Risks and Mitigation

| Risk | Mitigation |
|------|------------|
| Firebase downtime | Persistent queue and bounded retries |
| Invalid device tokens | Remove confirmed invalid registrations |
| Duplicate delivery | Job uniqueness and concurrent processing locks |
| Duplicate trigger requests | Future request idempotency support |
| Application restart | Durable MySQL job storage |
| Partial device failure | Individual delivery records |
| Large history dataset | Indexes and bounded pagination |
| Credential exposure | Environment variables and secret management |
| Unauthorized access | JWT validation and role checks |
| Slow external provider | Asynchronous processing and timeouts |
| Database contention | Bounded worker concurrency |
| Template modification | Immutable rendered notification snapshots |
| Flaky E2E tests | Isolated data and retrying assertions |
| Failed deployment | Versioned artifacts and rollback procedure |

---

## 25. Stretch Requirement

### JWT-Based Role Authorization

The selected stretch requirement is role-based access
control using JWT claims.

The application supports:

- USER.
- OPS.
- SUPPORT.
- SERVICE.

Authorization is enforced in Spring Security and
supplemented by resource ownership checks in the
application layer.

Tests verify that:

- Unauthenticated requests return 401.
- Authenticated callers without permission return 403.
- Users cannot remove another user's devices.
- Support users cannot modify templates.
- Service callers cannot access administrative operations.
- Operations users can perform authorized test sends.

---

## 26. Assumptions and Limitations

### 26.1 Assumptions

- An existing identity provider supplies valid JWTs.
- Recipient user records are available in MySQL.
- User IDs are stable identifiers.
- Firebase project configuration is available for
  real delivery verification.
- Browser notification permission is granted by
  the end user.
- All system timestamps use UTC.
- The local demonstration runs through Docker Compose.
- The React application demonstrates browser registration.
- Mobile platforms can register tokens through the API.

### 26.2 Limitations

- FCM acceptance does not guarantee device display.
- Exactly-once delivery cannot be guaranteed.
- Browser notification support depends on browser
  and operating system capabilities.
- Database-backed polling introduces processing delay.
- Large-scale messaging may require a dedicated broker.
- The initial application does not include a native
  Android or iOS application.
- The initial trigger API does not guarantee request
  idempotency.
- Production infrastructure deployment requires
  separate cloud configuration and authorization.

---

## 27. Acceptance Criteria

The following checklist will be updated as implementation
and verification are completed.

### Backend

- [ ] Device registration and removal work correctly.
- [ ] Multiple devices per user are supported.
- [ ] Template CRUD operations work correctly.
- [ ] Missing users and templates return 404.
- [ ] Missing variables return meaningful 400 responses.
- [ ] Rendered title and body limits are enforced.
- [ ] Notification submission returns HTTP 202.
- [ ] Background processing is independent of HTTP requests.
- [ ] Temporary failures are retried.
- [ ] Permanent failures are recorded.
- [ ] Notifications without devices are recorded as FAILED.
- [ ] Firebase message IDs are stored.
- [ ] Notification history supports all required filters.
- [ ] Pagination and newest-first sorting work correctly.
- [ ] Global JSON error handling is implemented.
- [ ] JWT authentication is enforced.
- [ ] Role-based authorization is verified.

### Frontend

- [ ] Dashboard displays accurate counts.
- [ ] Template editor supports live previews.
- [ ] Registered-user test notifications work.
- [ ] Raw-token test notifications work.
- [ ] Custom test messages work.
- [ ] History displays rendered notification content.
- [ ] Delivery details and errors are visible.
- [ ] Browser permission and registration work.
- [ ] Real browser notification delivery is verified.
- [ ] Loading, error and empty states are implemented.
- [ ] Desktop and mobile layouts are verified.

### Testing

- [ ] Backend line coverage reaches at least 80%.
- [ ] Service-layer mutation score reaches at least 60%.
- [ ] All API operations have integration tests.
- [ ] Failure paths have automated tests.
- [ ] Playwright scenarios pass three consecutive runs.
- [ ] Automated E2E tests avoid fixed sleeps.
- [ ] At least 100,000 historical notifications are seeded.
- [ ] Seeded history query performance is measured.

### DevOps and Documentation

- [ ] Docker Compose starts the required services.
- [ ] Environment-specific profiles are configured.
- [ ] GitHub Actions builds the backend and frontend.
- [ ] CI executes coverage and mutation checks.
- [ ] CI executes E2E tests.
- [ ] CI platform substitution is confirmed.
- [ ] AWS deployment and rollback plan is documented.
- [ ] README contains fresh-clone setup instructions.
- [ ] Design document reflects final implementation.
- [ ] AI_LOG.md contains three to five genuine corrections.
- [ ] No real credentials are committed to GitHub.
- [ ] Fresh-clone setup is independently verified.

## Remediation implementation notes

The current operational instructions and verification limitations are in the root README and docs/remediation-verification.md. V8 and V9 are additive Flyway migrations; do not edit previously applied migrations. The optional Firebase Compose override is for real local demonstration, while default Compose and PR E2E use mock FCM. DELETE /api/devices/by-token is ownership-scoped and idempotent, accepting the existing device-registration JSON (token/platform); it supports logout cleanup. A Firebase token belonging to another user must not be reassigned: revoke and rotate the browser subscription before registering under the new account. The worker's database status SENT confirms provider acceptance, not device receipt.

## Final database compatibility decision

Migration V9 uses a VIRTUAL generated active_name column with
a unique index. This preserves active template name uniqueness
while permitting reuse of soft-deleted names on MySQL and TiDB.

The worker uses a singleton database lock to serialize delivery
processing. Provider acceptance and database commit are not
atomic, so exactly-once delivery is not guaranteed.

See docs/final-verification.md for measured verification evidence
and outstanding integration limitations.
