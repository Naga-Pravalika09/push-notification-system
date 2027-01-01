# AI Usage Log

## 1. Purpose

AI tools were used as development assistants throughout the Push Notification System project. They helped with understanding concepts, debugging errors, reviewing implementation approaches, improving documentation, and validating technical decisions.

All generated suggestions were reviewed and tested before being incorporated into the project.

## 2. AI-Assisted Development Activities

### 2.1 Backend Development
- Used AI assistance to understand Spring Boot architecture and REST API implementation.
- Explored service, repository, controller, and DTO responsibilities.
- Reviewed authentication, authorization, and exception-handling approaches.
- Used AI suggestions to investigate asynchronous notification processing and retry handling.

### 2.2 Frontend Development
- Used AI to understand React component structure, hooks, and authentication state management.
- Investigated frontend-to-backend API communication.
- Used AI assistance to debug authentication and application integration issues.

### 2.3 Database Design and Optimization
- Used AI to understand indexing strategies and composite indexes.
- Reviewed notification history queries and database execution plans.
- Compared offset pagination and keyset pagination.
- Validated query performance using MySQL `EXPLAIN ANALYZE`.

### 2.4 Testing and Performance
- Used AI assistance to prepare k6 load-testing scripts.
- Reviewed performance metrics such as average response time, P95 latency, throughput, and HTTP failure rate.
- Used AI to interpret test results and identify areas requiring further investigation.

### 2.5 CI/CD and Deployment
- Used AI assistance to understand GitHub Actions workflows.
- Investigated SonarCloud configuration and analysis failures.
- Explored Docker and Docker Compose configuration.
- Used AI suggestions to troubleshoot deployment and environment configuration issues.

## 3. Examples of AI-Assisted Problem Solving

### Example 1: Docker Compose Backend Build Configuration

**Problem:** Docker Compose did not have a build context configured for the backend service, so the backend image could not be built through that service configuration.

**AI assistance:** Helped identify the missing build configuration.

**Resolution:** Added the backend Dockerfile and build context to the backend service in `docker-compose.yml`.

**Verification:** Confirmed that `backend/Dockerfile` exists.

### Example 2: Firebase Authentication Debugging

**Problem:** Needed to inspect the Firebase authentication state and token retrieval during frontend debugging.

**AI assistance:** Explained how Firebase authentication callbacks and ID token retrieval work.

**Resolution:** Reviewed the authentication flow and avoided retaining sensitive token logging in the application.

**Verification:** Removed the temporary token-logging changes before committing.

### Example 3: Database Performance Optimization

**Problem:** Needed to evaluate notification history queries with more than 100,000 records.

**AI assistance:** Helped identify suitable indexes and interpret query execution plans.

**Resolution:** Evaluated composite indexes and compared offset pagination with keyset pagination.

**Verification:** Used MySQL `EXPLAIN ANALYZE` to measure actual query execution times.

### Example 4: Load Testing

**Problem:** Needed to evaluate API behavior under concurrent requests.

**AI assistance:** Helped prepare a k6 script and interpret load-testing metrics.

**Resolution:** Executed tests with different virtual-user levels.

**Verification:** Recorded throughput, response times, and HTTP failure rates. The 100-VU test ran for 30 seconds. A five-minute sustained test remains pending.

### Example 5: Performance Documentation

**Problem:** Initial performance documentation contained pending dataset and query measurements.

**AI assistance:** Helped organize measured database statistics, index usage, query timings, and load-test results.

**Resolution:** Updated `docs/performance.md` with measured results and observations.

**Verification:** Compared the documented figures with the recorded MySQL and k6 test outputs.

## 4. Responsible AI Usage

- AI-generated code and recommendations were reviewed before use.
- Commands and configuration changes were checked against the actual project.
- Database and performance claims were based on measured results.
- Sensitive information, including authentication tokens and passwords, should not be committed or exposed in logs.
- AI-generated suggestions were not treated as automatically correct.
- Unverified performance improvements were not presented as completed results.

## 5. Limitations and Pending Work

- The five-minute sustained k6 load test is pending.
- Performance degradation observed at 300 virtual users requires further investigation.
- AI-generated recommendations require continued validation through tests and code review.

## 6. Conclusion

AI served as a supporting development and learning tool during the implementation of the Push Notification System. It helped accelerate debugging, improve technical understanding, explore optimization strategies, and organize project documentation.

Final implementation decisions and verification remained part of the development process.

## Remediation session — AI assistance record (2027-01-01)

AI assisted with source reconstruction from the supplied flattened archive,
Firebase identity mapping, ownership-safe device cleanup, worker serialization,
active template uniqueness, mock-mode Compose, CI and release documentation.
The first new React implementation failed ESLint because it synchronously
updated state inside an effect; initialize loading state from the existing
session instead. The first TypeScript build failed because NodeNext E2E
imports omitted the .js extension; correct the imports and rerun.

Both frontend lint and TypeScript/Vite builds subsequently passed. The Maven
wrapper could not fetch its distribution; the runner had Java 21 rather than 25,
no Docker engine and no working Chromium binary. Backend, Compose, real
Firebase, PIT, E2E and the performance targets are therefore not verified here.
The project owner must review all changes, execute the required checks and
explain the database-lock trade-off to the evaluation panel.

## Final remediation lessons - 2027-01-02

| AI-assisted mistake | Correction | Verification |
|---|---|---|
| Frontend health check used localhost and failed inside Nginx container. | Changed the health check to 127.0.0.1. | All Compose containers became healthy. |
| Playwright selectors matched multiple elements. | Used more specific accessible locators and notification assertions. | All three consecutive E2E runs passed. |
| JWT configuration tests contained nested Mockito stubbing. | Corrected the mock initialization and stubbing order. | Eight security tests passed and SonarQube quality gate passed. |
| V9 used a STORED generated column unsupported by TiDB ALTER TABLE. | Changed to an indexed VIRTUAL generated column and recovered the failed migration record. | MySQL tests passed, TiDB duplicate protection verified, and Render deployment succeeded. |

