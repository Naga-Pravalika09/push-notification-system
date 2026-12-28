-- Development and performance testing only.
-- Generate 120,000 historical notifications across 1,000 users.

USE push_notification_db;

SET @previous_time_zone = @@session.time_zone;
SET SESSION time_zone = '+00:00';

-- Prepare reusable sequence tables for bulk data generation.
DROP TEMPORARY TABLE IF EXISTS seed_digits;
DROP TEMPORARY TABLE IF EXISTS seed_numbers;
DROP TEMPORARY TABLE IF EXISTS seed_users;
DROP TEMPORARY TABLE IF EXISTS seed_existing;

CREATE TEMPORARY TABLE seed_digits (
    digit INT PRIMARY KEY
);

INSERT INTO seed_digits (digit)
VALUES (0), (1), (2), (3), (4),
       (5), (6), (7), (8), (9);

CREATE TEMPORARY TABLE seed_numbers (
    n INT PRIMARY KEY
);

-- Generate sequence values from 0 through 119999.
INSERT INTO seed_numbers (n)
WITH RECURSIVE sequence_1000 AS (
    SELECT 0 AS n

    UNION ALL

    SELECT n + 1
    FROM sequence_1000
    WHERE n < 999
),
sequence_120 AS (
    SELECT 0 AS n

    UNION ALL

    SELECT n + 1
    FROM sequence_120
    WHERE n < 119
)
SELECT a.n + (b.n * 1000)
FROM sequence_1000 a
CROSS JOIN sequence_120 b;

CREATE TEMPORARY TABLE seed_users (
    sequence_id INT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE
);

CREATE TEMPORARY TABLE seed_existing (
    sequence_id INT PRIMARY KEY
);

-- Keep the generated timestamps within 90 complete UTC days.
SET @seed_start = UTC_DATE() - INTERVAL 90 DAY;

START TRANSACTION;

-- Add synthetic users without modifying existing accounts.
INSERT INTO app_user (
    name,
    email,
    role,
    created_at
)
SELECT
    CONCAT('Performance User ', n + 1),
    CONCAT('perf-seed-', n + 1, '@example.invalid'),
    'USER',
    @seed_start
FROM seed_numbers s
WHERE n < 1000
  AND NOT EXISTS (
      SELECT 1
      FROM app_user u
      WHERE u.email = CONCAT(
          'perf-seed-', s.n + 1, '@example.invalid'
      )
  );

-- Resolve the generated user IDs.
INSERT INTO seed_users (
    sequence_id,
    user_id
)
SELECT
    s.n,
    u.id
FROM seed_numbers s
JOIN app_user u
    ON u.email = CONCAT(
        'perf-seed-', s.n + 1, '@example.invalid'
    )
WHERE s.n < 1000;

-- Identify already generated records for repeatable execution.
INSERT INTO seed_existing (sequence_id)
SELECT DISTINCT
    CAST(
        JSON_UNQUOTE(
            JSON_EXTRACT(n.variables, '$.seedSequence')
        ) AS UNSIGNED
    )
FROM notification n
JOIN seed_users u
    ON u.user_id = n.user_id
WHERE JSON_UNQUOTE(
    JSON_EXTRACT(n.variables, '$.seedSource')
) = 'performance-v1';

-- Insert completed notifications without queueing Firebase jobs.
INSERT INTO notification (
    user_id,
    template_id,
    variables,
    rendered_title,
    rendered_body,
    rendered_link,
    status,
    attempts,
    last_error,
    created_at,
    sent_at
)
SELECT
    u.user_id,

    NULL,

    JSON_OBJECT(
        'seedSource', 'performance-v1',
        'seedSequence', CAST(s.n AS CHAR),
        'orderId', CONCAT('PERF-', s.n + 1),
        'name', CONCAT('User ', MOD(s.n, 1000) + 1)
    ),

    CASE MOD(s.n, 5)
        WHEN 0 THEN 'Payment successful'
        WHEN 1 THEN 'Order shipped'
        WHEN 2 THEN 'Delivery update'
        WHEN 3 THEN 'Invoice generated'
        ELSE 'Account update'
    END,

    CONCAT(
        'Performance sample ',
        s.n + 1,
        ' for user ',
        MOD(s.n, 1000) + 1
    ),

    NULL,

    CASE
        WHEN MOD(FLOOR(s.n / 1000), 10) = 0
            THEN 'FAILED'
        ELSE 'SENT'
    END,

    CASE
        WHEN MOD(FLOOR(s.n / 1000), 10) = 0
            THEN 3
        ELSE 1
    END,

    CASE
        WHEN MOD(FLOOR(s.n / 1000), 10) = 0
            THEN 'UNAVAILABLE'
        ELSE NULL
    END,

    TIMESTAMPADD(
        SECOND,
        FLOOR(s.n * 7776000 / 120000),
        @seed_start
    ),

    CASE
        WHEN MOD(FLOOR(s.n / 1000), 10) = 0
            THEN NULL
        ELSE TIMESTAMPADD(
            SECOND,
            FLOOR(s.n * 7776000 / 120000) + 2,
            @seed_start
        )
    END

FROM seed_numbers s

JOIN seed_users u
    ON u.sequence_id = MOD(s.n, 1000)

LEFT JOIN seed_existing e
    ON e.sequence_id = s.n

WHERE e.sequence_id IS NULL;

-- Add one completed synthetic delivery per notification.
INSERT INTO notification_delivery (
    notification_id,
    device_id,
    raw_token,
    status,
    attempts,
    next_retry_at,
    fcm_message_id,
    last_error,
    created_at,
    updated_at,
    sent_at
)
SELECT
    n.id,

    NULL,

    NULL,

    n.status,

    n.attempts,

    n.created_at,

    CASE
        WHEN n.status = 'SENT'
            THEN CONCAT('synthetic-message-', n.id)
        ELSE NULL
    END,

    n.last_error,

    n.created_at,

    COALESCE(
        n.sent_at,
        TIMESTAMPADD(SECOND, 30, n.created_at)
    ),

    n.sent_at

FROM notification n

JOIN seed_users u
    ON u.user_id = n.user_id

WHERE JSON_UNQUOTE(
    JSON_EXTRACT(n.variables, '$.seedSource')
) = 'performance-v1'

AND NOT EXISTS (
    SELECT 1
    FROM notification_delivery d
    WHERE d.notification_id = n.id
);

COMMIT;

-- Report the generated dataset.
SELECT
    COUNT(*) AS synthetic_notifications,
    COUNT(DISTINCT n.user_id) AS synthetic_users,
    COUNT(DISTINCT DATE(n.created_at)) AS distinct_days,
    SUM(n.status = 'SENT') AS sent_count,
    SUM(n.status = 'FAILED') AS failed_count,
    SUM(n.status = 'QUEUED') AS queued_count
FROM notification n
JOIN seed_users u
    ON u.user_id = n.user_id
WHERE JSON_UNQUOTE(
    JSON_EXTRACT(n.variables, '$.seedSource')
) = 'performance-v1';

-- Remove temporary objects from the current connection.
DROP TEMPORARY TABLE seed_existing;
DROP TEMPORARY TABLE seed_users;
DROP TEMPORARY TABLE seed_numbers;
DROP TEMPORARY TABLE seed_digits;

SET SESSION time_zone = @previous_time_zone;