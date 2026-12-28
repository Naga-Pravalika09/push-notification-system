USE push_notification_db;

SET @previous_time_zone = @@session.time_zone;
SET SESSION time_zone = '+00:00';

-- Count all application users.
SELECT COUNT(*) AS total_users
FROM app_user;

-- Count all notifications, including existing records.
SELECT COUNT(*) AS total_notifications
FROM notification;

-- Count all device delivery records.
SELECT COUNT(*) AS total_deliveries
FROM notification_delivery;

-- Verify synthetic data volume and distribution.
SELECT
    COUNT(*) AS synthetic_notifications,
    COUNT(DISTINCT user_id) AS unique_users,
    MIN(created_at) AS oldest_notification,
    MAX(created_at) AS newest_notification,
    COUNT(DISTINCT DATE(created_at)) AS active_days
FROM notification
WHERE JSON_UNQUOTE(
    JSON_EXTRACT(variables, '$.seedSource')
) = 'performance-v1';

-- Verify successful and failed outcomes.
SELECT
    status,
    COUNT(*) AS total
FROM notification
WHERE JSON_UNQUOTE(
    JSON_EXTRACT(variables, '$.seedSource')
) = 'performance-v1'
GROUP BY status;

-- Synthetic records must never enter the worker queue.
SELECT COUNT(*) AS synthetic_queued_jobs
FROM notification_delivery d
JOIN notification n
    ON n.id = d.notification_id
WHERE d.status = 'QUEUED'
  AND JSON_UNQUOTE(
      JSON_EXTRACT(n.variables, '$.seedSource')
  ) = 'performance-v1';

-- Verify one synthetic delivery per notification.
SELECT COUNT(*) AS invalid_delivery_counts
FROM (
    SELECT n.id
    FROM notification n
    LEFT JOIN notification_delivery d
        ON n.id = d.notification_id
    WHERE JSON_UNQUOTE(
        JSON_EXTRACT(n.variables, '$.seedSource')
    ) = 'performance-v1'
    GROUP BY n.id
    HAVING COUNT(d.id) <> 1
) AS invalid_records;

-- Verify that every generated sequence is unique.
SELECT
    COUNT(*) AS total,
    COUNT(
        DISTINCT JSON_UNQUOTE(
            JSON_EXTRACT(variables, '$.seedSequence')
        )
    ) AS unique_sequences
FROM notification
WHERE JSON_UNQUOTE(
    JSON_EXTRACT(variables, '$.seedSource')
) = 'performance-v1';

SET SESSION time_zone = @previous_time_zone;