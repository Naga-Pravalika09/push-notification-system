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