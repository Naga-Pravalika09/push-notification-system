# Remediation verification and release gates

Work performed against the uploaded source archive, not a live checkout of
GitHub. The original archive had flattened paths and repeated filenames;
the working tree was reconstructed from file content, framework conventions,
and the design. The supplied patch series contains only remediation changes,
not an invented upstream history. Apply to a clean branch and inspect any
conflicts carefully. No remote changes or deployments were performed.

## Executed checks

| Check | Result |
|---|---|
| npm dependency installation (`npm ci --ignore-scripts --no-audit --no-fund --fetch-retries=0`) | PASS, 387 packages |
| npm run lint | PASS after fixing synchronous state update |
| VITE_AUTH_MODE=local npm run build | PASS after fixing NodeNext imports; chunk size warning |
| VITE_AUTH_MODE=firebase npm run build | PASS build only; does not prove Firebase config/login |
| Playwright test --list | PASS, nine discovered tests; none executed successfully here |
| Browser smoke attempt with intercepted API | BLOCKED: installed Chromium launcher has no Chromium binary |
| Python local config and signed development JWT helper | PASS in isolated temporary directory, no emitted secret values |
| YAML syntax of Compose and workflows | PASS syntax only |
| Maven wrapper clean verify | BLOCKED: Maven distribution download failed; Java 21 available, Java 25 required |
| Docker Compose | BLOCKED: no Docker executable/daemon |
| Database migrations, MySQL integration, TiDB | NOT RUN |
| Firebase Admin, real user identity and FCM browser push | NOT RUN: live configuration and browser needed |
| Three consecutive E2E runs, JaCoCo, PIT, GitHub Actions | NOT RUN; workflows/tests added, reports must be generated |
| 120k historical rows and performance regression | NOT RUN; existing reports describe earlier execution, not these changes |
| Deployment | NOT RUN |

## Previously reported issues

| Finding | Code change | Verification |
|---|---|---|
| Production Firebase JWT-to-app-user mapping | ProductionJwtConfig, FirebaseJwtDecoder; DB role, verified UID, separate service identity | Code/tests, no live staging/prod proof |
| Device removal on logout | AuthProvider, browserRegistration, DeviceController/Service | Implemented; full E2E blocked |
| Token reassignment | reject foreign ownership; revoke/rotate on account switch | Implemented; multi-tab/device real Firebase validation outstanding |
| Login/refresh registration | useBrowserRegistration, explicit permission, registration refresh | Implemented; real browser validation outstanding |
| Fresh-clone Docker Compose | internal DB host, required generated secrets, builds, health checks, mock login | YAML/build checks only; full Compose smoke required |
| Firebase environment | optional real Compose override and public env example; no credentials in archive | Live integration not verified |
| Soft-deleted template names | V9 generated active name uniqueness, active-only repository checks | Migration/DB tests not run |
| Staging Firebase Admin | real Firebase and production decoder | Requires staging credentials and runtime verification |
| Multi-instance worker race | V8 singleton lock, READ COMMITTED; serialized processing | Regression test written, not run |
| Foreground notification click | appLink passed to service worker click handler; validated HTTPS navigation | real foreground/background click test pending |
| System.err | SLF4J provider/auth logging without secret values | source inspection; verify runtime logging |
| TiDB compatibility | removed SKIP LOCKED; no claim all migrations/queries work | execute V1–V9 and concurrency suite on target TiDB |
| E2E three consecutive runs | deterministic local mock CI with zero retries and independent fixtures | not demonstrated; require all 3 runs green |

## Important residual risks and decisions

- Singleton worker lock favors correctness and portability over throughput. FCM
  runs in a database transaction and a process crash after FCM acceptance but
  before commit may duplicate delivery. Not exactly-once delivery.
- Sign-out tries server deletion and FCM revocation; a provider outage and
  inaccessible backend can prevent safe logout. A notification already accepted
  by FCM before logout cannot be recalled. Test cross-tab and browser data-clearing
  scenarios; stale subscriptions may still need FCM UNREGISTERED cleanup.
- Production SERVICE authentication intentionally fails closed without an
  independently configured machine identity provider and DB SERVICE user. Live
  machine JWT and Firebase browser JWT must both be validated prior to deployment.
- V9 uses generated columns; test exact MySQL/TiDB and migration from existing
  V7 data. Do not roll back uniqueness blindly after names have been reused.
- Vercel routes preserve current configured Render target; verify deployment
  identity/domain and routing. No deployment health assertion.
- Frontend build warns of a large bundle. Code splitting is a future improvement.
- Original archive included a credential-bearing test environment file;
  excluded from the reconstructed tree and exports. Rotate affected credentials
  through the relevant service; audit existing Git history and ignore files.
  No secret values are included in this report.
- Capstone acceptance includes real browser push, trigger response latency,
  correct history and filters over 100k+ records, 80% line coverage, 60%+ service
  mutation score, three consecutive successful E2E runs and a working GitHub Actions
  pipeline. Do not present this project as fully working until those gates pass.

## Recommended verification order

1. Apply patches to remediation branch and resolve tree/line-ending differences.
2. Run backend verify, migrations and repository/security/concurrency tests.
3. Run fresh Compose smoke, seed local fixtures and three E2E runs.
4. Run real Firebase test using provisioned credentials and linked accounts.
5. Verify performance fixture counts, history/status/date filters, k6 p95 and
   service mutation/coverage thresholds; fix any regressions.
6. Check GitHub Actions PR status, review changes, then merge only after
   approval. Use the deployment plan for separately approved staging rollout.
## Follow-up Local Verification

Date: 2027-01-02

The following results supersede the earlier unverified
statuses where successful local execution was confirmed.

| Verification | Actual Result |
|---|---|
| Backend tests | 227 passed, zero failures, errors or skips |
| JaCoCo coverage gate | Passed |
| PIT mutation threshold | Passed |
| Frontend ESLint | Passed |
| Frontend TypeScript and Vite build | Passed |
| Docker Compose | All three services healthy |
| Manual mock notification workflow | Passed |
| E2E consecutive runs | Three successful runs |
| Firebase login | Passed |
| Real Firebase device registration | Passed |
| Real browser notification reception | Confirmed |
| Device removal on logout | Zero remaining for tested device |
| Device conflict recovery | HTTP 409 followed by 201 |
| Production development-JWT rejection | HTTP 401 |
| Performance dataset | 120,019 notifications |
| k6 HTTP failure rate | 0% |
| k6 P95 response time | 156.95 ms |
| Credential tracking check | Checked sensitive paths not tracked |

Remaining verification:
- GitHub Actions execution on the pull request.
- Actual staging and production deployment.
- Exact target TiDB compatibility.
- Independent foreground/background click-navigation evidence.
- Production service-to-service identity configuration.
- Sustained and higher-concurrency load testing.

CI/CD uses GitHub Actions following the updated
capstone requirement.