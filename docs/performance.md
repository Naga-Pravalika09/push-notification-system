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
| Synthetic users | 1000 | Pending |
| Synthetic notifications | 120000 | Pending |
| Synthetic deliveries | 120000 | Pending |
| Distinct dates | 90 | Pending |
| Sent notifications | 108000 | Pending |
| Failed notifications | 12000 | Pending |
| Queued synthetic deliveries | 0 | Pending |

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

| Query | Index selected | Execution time |
|---|---|---|
| Latest notifications | Pending | Pending |
| User filter | Pending | Pending |
| Status filter | Pending | Pending |
| User and status filter | Pending | Pending |
| Date range filter | Pending | Pending |
| Dashboard aggregation | Pending | Pending |
| Deep pagination | Pending | Pending |

## API performance

| Endpoint | Median response time | Slowest observed |
|---|---|---|
| GET /api/dashboard | Pending | Pending |
| GET /api/notifications | Pending | Pending |
| Filtered history | Pending | Pending |
| Notification details | Pending | Pending |

## Observations

Record measured performance and query plan findings here.

## Trade-offs

Offset pagination supports direct page navigation.
Deep offsets may require scanning many index entries.

Cursor pagination is a potential improvement for
larger notification histories.