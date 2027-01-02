# Capstone verification record — Push Notification System

**Evidence cutoff:** 2 January 2027 (IST). This document records reported and supplied verification evidence, not a claim that every deployment, security or failure scenario has been independently exercised. Earlier archive-only results remain in [remediation-verification.md](remediation-verification.md); this addendum supersedes their "not run" status only for checks listed as passed below.

## Release history

- Main remediation: [PR #32](https://github.com/Naga-Pravalika09/push-notification-system/pull/32), merged at `5b7d912`. Original remediation commits were retained, with additional Docker health, E2E locator, performance URL and JWT coverage fixes.
- Production hotfix: branch `fix/tidb-v9-migration`, merged after green PR checks as reported. Record the final hotfix merge SHA and GitHub Actions run URLs from the repository before submission.
- Deployment: Render hosts Spring Boot; Vercel hosts React; TiDB Cloud provides the production SQL database. Firebase Authentication and Cloud Messaging are external integrations. AWS is the proposed deployment/rollback architecture, not deployed AWS infrastructure.
- Jenkins was removed from the required scope per mentor's update, as reported by the project owner. GitHub Actions runs build/test, Docker, E2E, mutation testing and Sonar analysis.

## Verification evidence

| Check | Evidence/result | Scope |
|---|---|---|
| Backend build and coverage | Maven output: 227 tests, 0 failures, 0 errors, 0 skipped; JaCoCo checks met; BUILD SUCCESS. The configured line-coverage floor is 80%. | Initial remediation |
| Production JWT configuration tests | Eight focused tests passed after correcting nested Mockito stubbing; later complete backend verification and migration hotfix verification reported successful. | Mocked external verifiers; application validation and authorization logic |
| Frontend lint and build | ESLint completed; TypeScript/Vite build succeeded (large chunk warning). | Local mock build |
| Playwright | Three consecutive runs passed, zero failed tests per run; suite contained nine tests and retries were disabled. | Local mock notification flow |
| PIT mutation tests | Build success previously reported; GitHub checks subsequently reported green. The configured service mutation floor is 60%. Record the exact final score and artifact URL; do not fabricate an exact score. | Service-layer mutations |
| GitHub Actions / SonarQube | Initially Sonar new-code coverage failed at 27.63%; only ProductionJwtConfig.java was uncovered. Eight tests added; all PR checks subsequently reported green. Hotfix checks also reported green. | Final exact coverage percentage not supplied |
| Fresh Docker Compose | MySQL, backend and frontend healthy; after V9 hotfix, fresh isolated Compose startup and health check again reported passed. | Local mock mode, separate volume; old data preserved |
| Real Firebase | Browser registered a real token, local logout removal count returned zero, notification receipt reported. A production-profile smoke check rejected local JWT with HTTP 401. | Real Firebase local integration / security smoke |
| Production migration | Initial Render deploy failed at V9, SQL error 3106 (TiDB cannot add a stored generated column via ALTER TABLE). V8 succeeded, V9 failed before changing push_template. Replaced STORED with VIRTUAL; isolated TiDB test rejected duplicate active name. After targeted cleanup of failed V9 metadata, hotfix deployed; both V8 and V9 reported success=1. | Existing production TiDB upgrade |
| Production login | Firebase account lookup succeeded but /api/me returned 401 because local user 45 did not exist in production. Provisioned the intended OPS account by verified Firebase UID; production dashboard loaded with actual application ID 3. | Vercel → Render → TiDB |
| Production delivery | Screenshot: notification #1, Production Verification, user ID 3, SENT, attempts 1; sent today 1, failed today 0. | Production backend delivery recorded; physical browser popup/click should be recorded separately |
| Historical dataset | MySQL query: 120,019 notification rows; 120,017 delivery rows. | Local synthetic performance database, not production |
| k6 notification history | 100 VUs, 30 seconds, 2,781 requests, 5,562 checks, 0 HTTP failures, 100% checks passed. See measured metrics below. | Local history endpoint; not the trigger API or production load |

### Latest local history load test

| Metric | Measured value |
|---|---:|
| HTTP requests | 2,781 |
| Checks succeeded | 5,562 / 5,562 (100%) |
| HTTP failure rate | 0.00% |
| Throughput | 89.64 requests/sec |
| Average latency | 88.99 ms |
| Median latency | 44.54 ms |
| P90 latency | 96.91 ms |
| P95 latency | 156.95 ms |
| Maximum latency | 1.47 s |
| Peak virtual users | 100 |
| Planned duration | 30 seconds |

These results supersede only the previous 100-VU history run's measured metrics, not the historical 300-VU observations or five-minute sustained test. The latter remains outstanding. Earlier query plans and index measurements are in [performance.md](performance.md).

## Previously reported issues

| Issue | Disposition |
|---|---|
| Production Firebase JWT → application user | Production OPS login verified after explicit UID provisioning; external machine identity is a separate configuration. |
| Device removal on logout | Local real-device removal reported verified and mock E2E passed; repeat with production browser. |
| Token reassignment between users | Foreign ownership is rejected; specific real two-account and multi-tab switching scenarios still need evidence. |
| Token registration on login and refresh | Mock E2E passed; actual Firebase registration and refresh checks reported locally. Production re-login and refresh verification should be recorded. |
| Fresh-clone Docker Compose failures | Corrected build/runtime setup, port conflict handling and IPv4 frontend health check; fresh isolated Compose passed after hotfix. |
| Firebase environment configuration | Local real Firebase and production OPS login/delivery verified; staging environment not independently verified. |
| Soft-deleted template name reuse | Repository tests passed; virtual generated unique constraint fixes TiDB failure. Repeat through production UI and record reuse. |
| Staging Firebase Admin | Configuration corrected; staging runtime evidence not supplied. |
| Multi-instance worker race | Singleton database lock implemented and regression tests included. Real concurrent multi-instance stress and crash-after-send behavior remain unverified. |
| Foreground notification click navigation | Handler implemented; actual production foreground/background click navigation evidence still needed. |
| System.err | Firebase adapter/auth errors use SLF4J; avoid logging secret/token values. |
| TiDB native queries | Production migration and one notification delivery verified; this is not proof of every concurrent query and database edge case. |
| E2E three consecutive runs | Three zero-failure runs reported; preserve the CI artifacts. |

## Remaining acceptance evidence before claiming complete capstone sign-off

1. Demonstrate `POST /api/notifications` with a SERVICE identity, record HTTP 202 and measured request duration, then show the real registered browser receiving the notification. The OPS test console uses a different endpoint, `POST /api/notifications/test`. Local dev SERVICE tokens are never accepted in production.
2. Demonstrate a failed send and its error in history. Mock token `fail-capstone` simulates retryable UNAVAILABLE; `invalid-capstone` simulates non-retryable INVALID_ARGUMENT. Mark these as simulated, not live FCM errors.
3. Verify history filters (user, status, dates and pagination) against local seeded data. Prior E2E and history load testing already support this; preserve specific demo evidence.
4. Finish production template CRUD/name reuse, browser popup/click, sign-out/remove and re-login/refresh checks if these have not already been recorded.
5. Preserve final CI artifacts (JaCoCo HTML/CSV, PIT HTML/XML, three E2E reports, k6 summary), exact final commit SHA, Sonar result, and deployment evidence. Retain the current non-secret screenshots and logs; redact actual credentials, tokens, account identifiers as appropriate.
6. Confirm credential rotation and Git history audit for any credentials previously exported; file ignore settings alone do not prove old credentials are absent. Never include secrets or credential files in the submission.
7. Review README, design, performance and release documents for final consistency. In particular, automated Render deployment did occur after GitHub merges. V9 uses an indexed VIRTUAL generated column, not STORED. The previous local database retains the old V9 checksum; new local reads/writes use a separately initialized volume, and the old database has not been silently repaired or erased.
8. If staging, production machine authentication or full multi-instance concurrency are not exercised, disclose these limitations. A singleton worker lock prioritizes correctness over throughput and cannot guarantee exactly-once FCM delivery. A service identity requires a separate trusted issuer and explicit application SERVICE account.

## Deliverables and review

The capstone specification requests README, design doc (component flow, schema, APIs, security and trade-offs), AI_LOG, Compose, seed scripts, CI, AWS deployment/rollback plan and testing evidence. GitHub Actions is the mentor-approved alternative to Jenkins. JWT roles, Testcontainers and k6 are implemented stretch items. Review the live demo's core flow, failure handling, design trade-offs, and the 20-minute live-change portion.

Do not interpret a passing quality gate, a deployed application, or a single successful notification as proof that every acceptance criterion and production risk is closed.

## Final local acceptance checks

- SERVICE trigger: notification ID 1, user ID 42.
- Template variables correctly rendered.
- Final status: SENT, attempts: 1.
- Creation-to-SENT time: approximately 254 ms.
- Temporary provider failure: notification ID 2.
- Final status: FAILED, attempts: 3.
- Failure reason: UNAVAILABLE.
- Fresh isolated Docker Compose environment passed.
- Production Flyway V8 and V9 confirmed successful.

The SERVICE trigger and retry tests used the local mock provider.

## Real Firebase SERVICE API verification - 2027-01-02

- SERVICE API triggered a template-based notification.
- Actual Firebase browser notification was received.
- Notification ID: 1
- Final delivery status: SENT
- Delivery attempts: 1
- Last error: None

The complete SERVICE-to-browser notification flow was
successfully demonstrated in the local real-Firebase environment.
