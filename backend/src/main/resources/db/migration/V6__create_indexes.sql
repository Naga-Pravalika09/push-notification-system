-- Active templates ordered newest first
CREATE INDEX idx_template_active_created
    ON push_template (
        is_deleted,
        created_at DESC,
        id DESC
    );

-- Latest notification history
CREATE INDEX idx_notification_created
    ON notification (
        created_at DESC,
        id DESC
    );

-- Notification history filtered by user
CREATE INDEX idx_notification_user_created
    ON notification (
        user_id,
        created_at DESC,
        id DESC
    );

-- Notification history filtered by status
CREATE INDEX idx_notification_status_created
    ON notification (
        status,
        created_at DESC,
        id DESC
    );

-- Notification history filtered by user and status
CREATE INDEX idx_notification_user_status_created
    ON notification (
        user_id,
        status,
        created_at DESC,
        id DESC
    );

-- Background worker pending job lookup
CREATE INDEX idx_delivery_pending_jobs
    ON notification_delivery (
        status,
        next_retry_at,
        id
    );