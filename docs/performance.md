# Database Performance Validation

## Objective

Validate notification history and dashboard performance
with more than 100,000 notification records.

## Environment

- Java 25
- Spring Boot 4.2.1
- MySQL 8.0.46
- Windows 11
- React and TypeScript

## Dataset

| Metric | Expected | Actual |
|---|---:|---:|
| Synthetic users | 1000 | 1005 |
| Synthetic notifications | 120000 | 120023 |
| Synthetic deliveries | 120000 | 120034 |
| Distinct dates | 90 | 92 |
| Sent notifications | 108000 | 108017 |
| Failed notifications | 12000 | 12006 |
| Queued synthetic deliveries | 0 | 0 |

### Status distribution

| Table | Status | Count |
|---|---|---:|
| Notification | SENT | 108017 |
| Notification | FAILED | 12006 |
| Delivery | SENT | 108028 |
| Delivery | FAILED | 12006 |
## Seed scripts

- scripts/seed-performance.sql
- scripts/verify-performance.sql
- scripts/analyze-performance.sql

## Indexing strategy

Composite indexes support filtering by user, status
and creation time.

The notification history uses descending creation time
and notification ID for deterministic ordering.

The worker uses an index on status, next retry time
and delivery ID.

## Query performance

Measured using MySQL EXPLAIN ANALYZE.

| Query | Index selected | Execution time |
|---|---|---:|
| Latest notifications | idx_notification_created | 1.76 ms |
| User filter | idx_notification_user_created | 0.341 ms |
| Status filter | idx_notification_status_created | 2.97 ms |
| User and status filter | idx_notification_user_status_created | 0.099 ms |
| Date range filter | idx_notification_created | 0.167 ms |
| Dashboard aggregation (user and status) | idx_notification_user_status_created | 62 ms |
| Deep pagination (OFFSET 19980) | Table scan and sort | 626 ms |
| Keyset pagination | idx_notification_created | 0.414 ms |


## API performance

### GET /api/notifications

Test configuration:
- Virtual users: 100
- Duration: 30 seconds
- Total requests: 2061

| Metric | Result |
|---|---:|
| Average response time | 487.23 ms |
| Median response time | 393.27 ms |
| P90 response time | 595.69 ms |
| P95 response time | 1.2 s |
| Maximum response time | 4.91 s |
| Throughput | 63.63 requests/sec |
| HTTP failure rate | 0% |

## Observations

1. The database successfully handled more than 120,000
   notification records and 120,000 delivery records.

2. Composite indexes improved filtered notification
   history queries.

3. The combined user and status filter executed in
   approximately 0.099 ms.

4. Deep offset pagination (OFFSET 19980) took
   approximately 626 ms in the measured run.

5. Keyset pagination took approximately 0.414 ms
   in the measured run, showing a significant
   improvement for deep pagination.

6. At 100 virtual users, the notification history
   endpoint achieved approximately 63.63 requests/sec
   with zero HTTP failures in the 30-second test.

7. At 300 virtual users, the system experienced
   approximately 2.45% HTTP failures and increased
   response latency, indicating performance degradation
   under higher concurrency.

## Trade-offs

### Offset pagination
- Supports direct page-number navigation.
- Simple to implement and integrate with the UI.
- Deep offsets can require scanning many records.

### Keyset pagination
- Uses the last record's timestamp and ID as a cursor.
- More efficient for deep pagination.
- Does not naturally support jumping directly to an
  arbitrary page number.

### Composite indexes
- Improve frequently used filtering and sorting queries.
- Increase storage requirements.
- Add overhead to inserts and updates.

## Post-remediation Performance Verification

Date: 2027-01-02

Environment:
- Java 25
- MySQL 8.0.46
- Docker Compose
- Windows
- Grafana k6

Dataset:
- Notification records: 120,019
- Delivery records: 120,017

Load test:
- Endpoint: GET /api/notifications
- Virtual users: 100
- Duration: 30 seconds

| Metric | Result |
|---|---:|
| HTTP requests | 2,781 |
| Successful checks | 5,562/5,562 |
| HTTP failure rate | 0% |
| Average response time | 88.99 ms |
| Median response time | 44.54 ms |
| P90 response time | 96.91 ms |
| P95 response time | 156.95 ms |
| Maximum response time | 1.47 s |
| Throughput | 89.64 requests/sec |

Conclusion:
The remediated notification history API handled the
100-user local load test with no HTTP failures.

These results apply to the measured local environment
and do not establish production performance guarantees.
Higher concurrency and sustained load require
additional testing.

## Latest remediation performance verification

100 virtual users, 30-second local history API load test:

- Notification records: 120019
- Delivery records: 120017
- HTTP requests: 2781
- Successful checks: 5562 out of 5562
- Average response time: 88.99 ms
- P95 response time: 156.95 ms
- Throughput: 89.64 requests/sec
- HTTP failure rate: 0%

These measurements apply to the local notification history API,
not production throughput or trigger API performance.
