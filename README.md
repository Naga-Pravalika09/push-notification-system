# Push Notification System

Spring Boot API and durable MySQL delivery queue, React operations console,
Firebase Cloud Messaging adapter, and a mock provider for local development.
The full design is in [docs/design.md](docs/design.md). See
[verification status](docs/remediation-verification.md) before treating the
application as release-ready.

## Start from a fresh clone (local mock mode)

Requirements: Docker Engine/Desktop with Compose v2, Python 3, and internet access
for initial image and dependency downloads. Run these from the repository root:

```sh
python scripts/setup-local.py
docker compose up --build --wait
python scripts/seed-local.py
python scripts/generate-token.py --user 45
```

Open http://localhost:3000. Paste the printed development JWT in the login form.
It expires after one hour. The API is on http://localhost:8081 and public health
is at /actuator/health; the frontend uses /api through Nginx.

Demo accounts: 45 OPS, 43 SUPPORT, 42 USER, 46 USER (no devices), 44 SERVICE
(for API triggers, not interactive login). Run the token generator with another
ID to select its seeded role. Never use these tokens outside local dev.

1. Open **Devices**, register a mock device as OPS.
2. Open **Templates**, create a template.
3. Open **Send notification**, select user ID 45 and your template or a custom
   message. The worker reports SENT after the mock provider accepts the job.
4. Open **History**, filter by user and status, inspect the rendered content
   and individual delivery result. Sign out to remove that browser registration.
5. Test raw tokens with prefixes `fail-`, `gone-`, `invalid-` to simulate
   retryable, unregistered and invalid argument errors.

No Firebase account is required in this mode. The UI explicitly labels simulated
delivery. It does not produce real OS push notifications.

To load the required historical test dataset (local only):

```sh
python scripts/seed-local.py --performance
```

Stop containers with `docker compose down`. The named database volume persists.
Do not delete volumes or reset the database unless you intentionally want to
lose its contents; if existing data was initialized using different passwords,
retain the original configuration or use a new isolated Compose project.

## Real Firebase browser demonstration

1. In a dedicated Firebase project enable email/password Authentication and
   Cloud Messaging, create the web app, generate a Web Push public VAPID key,
   authorize localhost, and create test Firebase users.
2. Put Admin credentials outside the repository (never commit them). Extend
   the root .env generated above with the public VITE_FIREBASE_* values from
   frontend/.env.example and FIREBASE_ADMIN_FILE pointing to the credential
   file; the backend container runs as UID 10001 and must be able to read the
   mounted secret. Grant only the required read access, not global permissions.
3. Run `docker compose -f docker-compose.yml -f docker-compose.firebase.yml up --build --wait`.
   The override retains the local dev profile only, but enables real FCM and Firebase login.
4. Seed dev accounts using `python scripts/seed-local.py`. In your *local*
   database, link each existing application user to the correct verified Firebase
   user UID by setting app_user.firebase_uid. Do not auto-link by email or accept
   roles claimed by the browser. Use parameterized SQL or an administrator tool.
5. Sign in with the linked Firebase email/password, allow push, register the browser,
   then test foreground, background and click navigation. Test login on two separate
   accounts, sign-out, re-login, and delivery to multiple devices. Local SERVICE
   JWTs allow triggering the API in this dev profile.

For staging/prod use HTTPS, separate Firebase project, ADC, a separate database,
`SPRING_PROFILES_ACTIVE=staging` or `prod`, DB_URL/DB_USERNAME/DB_PASSWORD and
FIREBASE_PROJECT_ID. Browser identities derive roles from the stored user; service trigger
requires independent machine issuer/audience/subject and SERVICE_APP_USER_ID.
Never use local JWTs in production. See [deployment plan](docs/deployment-plan.md).

## Tests

- Backend: Java 25 + Docker for Testcontainers; `cd backend && ./mvnw clean verify`.
- Mutation: `./mvnw test-compile org.pitest:pitest-maven:mutationCoverage`.
- Frontend: Node 22; `cd frontend && npm ci && npm run lint && npm run build`.
- E2E: start local Compose, seed, install Chromium (`npx playwright install chromium`),
  set `VITE_AUTH_MODE=local` and `E2E_JWT` to the OPS token. From frontend run
  `npm run test:e2e` three consecutive times with zero retries. CI saves separate reports.
  Real Firebase push requires a separate manual/browser integration test.

The GitHub Actions workflows define checks, not proof that checks
passed. GitHub Actions verifies changes. The configured Render service automatically deploys merged changes from main.


## Final verification

See [Final Verification Report](docs/final-verification.md)
for executed tests, performance results, production deployment
evidence and remaining limitations.

The application has been deployed using Render, Vercel and TiDB Cloud.
The AWS architecture remains a proposed deployment plan.
