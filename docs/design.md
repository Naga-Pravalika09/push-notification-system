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