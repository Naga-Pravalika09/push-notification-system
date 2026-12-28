USE push_notification_db;

-- Select a synthetic user for repeatable filter tests.
SET @test_user_id = (
    SELECT id
    FROM app_user
    WHERE email = 'perf-seed-1@example.invalid'
);

-- 1. Latest notification history.
EXPLAIN ANALYZE
SELECT id, user_id, rendered_title,
       status, attempts, created_at
FROM notification
ORDER BY created_at DESC, id DESC
LIMIT 10;

-- 2. Filter notifications by user.
EXPLAIN ANALYZE
SELECT id, user_id, rendered_title,
       status, created_at
FROM notification
WHERE user_id = @test_user_id
ORDER BY created_at DESC, id DESC
LIMIT 10;

-- 3. Filter failed notifications.
EXPLAIN ANALYZE
SELECT id, rendered_title,
       status, attempts, last_error
FROM notification
WHERE status = 'FAILED'
ORDER BY created_at DESC, id DESC
LIMIT 10;

-- 4. Filter by user and status together.
EXPLAIN ANALYZE
SELECT id, user_id, rendered_title,
       status, created_at
FROM notification
WHERE user_id = @test_user_id
  AND status = 'SENT'
ORDER BY created_at DESC, id DESC
LIMIT 10;

-- 5. Filter recent records by date range.
EXPLAIN ANALYZE
SELECT id, user_id, status, created_at
FROM notification
WHERE created_at >= UTC_TIMESTAMP() - INTERVAL 7 DAY
  AND created_at < UTC_TIMESTAMP()
ORDER BY created_at DESC, id DESC
LIMIT 20;

-- 6. Count recent dashboard activity.
EXPLAIN ANALYZE
SELECT status, COUNT(*) AS total
FROM notification
WHERE created_at >= UTC_TIMESTAMP() - INTERVAL 7 DAY
GROUP BY status;

-- 7. Measure a deep history page.
EXPLAIN ANALYZE
SELECT id, user_id, rendered_title,
       status, created_at
FROM notification
ORDER BY created_at DESC, id DESC
LIMIT 10 OFFSET 90000;

-- 8. Measure the pagination count query.
EXPLAIN ANALYZE
SELECT COUNT(*)
FROM notification
WHERE status = 'FAILED';

-- 9. Check the pending delivery lookup.
EXPLAIN ANALYZE
SELECT id
FROM notification_delivery
WHERE status = 'QUEUED'
  AND next_retry_at <= CURRENT_TIMESTAMP(6)
ORDER BY next_retry_at ASC, id ASC
LIMIT 1;