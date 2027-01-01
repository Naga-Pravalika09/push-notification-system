# Deployment and rollback plan (proposed, not deployed by this change)

## AWS architecture

- React static build: S3 private bucket + CloudFront with HTTPS; route /api/*
  to an ALB rather than static SPA fallback. Use non-local Firebase config.
- Spring Boot API and worker: ECS Fargate in private subnets, ALB health checks
  /actuator/health, a separate worker-enabled task configuration or a single
  active worker initially. Multiple instances serialize on the database row.
- Database: RDS MySQL with encryption, automated backups and private security
  groups. Verify exact engine version and V1–V9 using a restored staging copy.
- IAM: least-privilege task role, Secrets Manager or approved workload identity
  for Firebase credentials; restrict access to DB secrets. No secrets in ECR or Git.
- ECR immutable tags and digests; CloudWatch logs, alarms on failed/queued delivery
  age, worker transaction errors, API 5xx, database connections and CPU. Use
  TLS and rate limits at the edge.

## Release checklist

1. Rotate any credentials that were included in historical exports; ensure Git
   and build artifacts contain none. Configure environment-specific Firebase users
   and link app_user.firebase_uid. Configure independent trusted service issuer,
   audience, subject and SERVICE_APP_USER_ID.
2. GitHub Actions must pass backend verification, PIT, npm lint/build, Docker and
   three E2E runs. Repeat 120k-row performance checks. Verify real browser FCM.
3. Backup/snapshot production DB, record image digests and current Flyway version.
   Rehearse restore in staging; test TiDB separately if it is the chosen database.
4. Run V8 and V9 against staging. For production pause workers and template writes
   for migration and deploy all backend instances together (old workers ignore V8).
   Ensure migrations succeed before enabling traffic. Do not edit existing migration
   checksums or run Flyway clean/repair as a shortcut.
5. Deploy new tasks with worker disabled initially; validate /health, /api/me,
   device and template ownership/authorization, history and test delivery.
   Shift ALB traffic after checks, enable workers, observe errors and queue age.
6. Deploy static frontend and verify deep links, auth, browser permission and clicks.
   Validate from a separate browser profile and record evidence.

## Rollback

- Disable worker and pause trigger/template writes if integrity or duplicate
  delivery is suspected. Route traffic to previous verified image/task definition
  and previous frontend build. Keep V8 and V9 in place initially; older software may
  re-reserve deleted names and old workers are not safe alongside new workers.
- Do not automatically drop V8/V9 or reverse the active-name constraint: a reused
  name may now have multiple historical rows and the former unique constraint
  cannot be restored without review. Prefer a forward compatibility fix; for a
  destructive schema rollback use a rehearsed point-in-time restore to a new
  database and plan reconciliation of all writes after the snapshot.
- Reconcile ambiguous in-flight FCM outcomes (at-least-once). Re-enable delivery
  only after health, authorization, history, and worker checks pass.
- Confirm recovery metrics and document incident/rollback timestamps.

## Render and Vercel (existing alternative)

Render should build backend/Dockerfile from backend/, set health check
/actuator/health, select prod profile, provide the TLS DB URL and credentials,
Firebase project and Admin credentials securely, and machine JWT settings if needed.
Vercel root is frontend; build with Node 22 and VITE_FIREBASE_* public settings,
VITE_AUTH_MODE=firebase. frontend/vercel.json retains the original Render API
target and adds explicit SPA routes; verify the target belongs to your deployment.
These settings are not evidence that a deployment is live or healthy.

## Production deployment verification - 2027-01-02

- Render backend deployed successfully after the TiDB migration hotfix.
- Vercel frontend authenticated a provisioned Firebase OPS account.
- TiDB migrations V8 and V9 completed successfully.
- V9 uses an indexed VIRTUAL generated column for active template names.
- A production notification reached SENT on its first delivery attempt.
- GitHub Actions checks passed before merging the hotfix.

The failed V9 migration was recovered after confirming a backup,
inspecting the unchanged template schema, testing the corrected
migration in an isolated database, and removing only its failed
Flyway history entry.

The previous local MySQL volume was preserved. A new isolated
Compose environment passed startup and health verification.

This deployment uses Render and Vercel, not AWS.
