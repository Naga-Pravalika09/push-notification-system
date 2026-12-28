CREATE TABLE notification_delivery (
    id BIGINT NOT NULL AUTO_INCREMENT,

    notification_id BIGINT NOT NULL,

    device_id BIGINT NULL,

    raw_token VARCHAR(2048)
        CHARACTER SET ascii
        COLLATE ascii_bin
        NULL,

    status VARCHAR(10) NOT NULL DEFAULT 'QUEUED',

    attempts INT NOT NULL DEFAULT 0,

    next_retry_at TIMESTAMP(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6),

    fcm_message_id VARCHAR(255) NULL,

    last_error TEXT NULL,

    created_at TIMESTAMP(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6),

    updated_at TIMESTAMP(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

    sent_at TIMESTAMP(6) NULL DEFAULT NULL,

    CONSTRAINT pk_notification_delivery
        PRIMARY KEY (id),

    CONSTRAINT fk_delivery_notification
        FOREIGN KEY (notification_id)
        REFERENCES notification(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_delivery_device
        FOREIGN KEY (device_id)
        REFERENCES device(id)
        ON DELETE SET NULL,

    CONSTRAINT uk_delivery_notification_device
        UNIQUE (notification_id, device_id),

    CONSTRAINT chk_delivery_status
        CHECK (status IN ('QUEUED', 'SENT', 'FAILED')),

    CONSTRAINT chk_delivery_attempts
        CHECK (attempts >= 0),

    CONSTRAINT chk_delivery_sent_at
        CHECK (
            (status = 'SENT' AND sent_at IS NOT NULL)
            OR
            (status <> 'SENT' AND sent_at IS NULL)
        ),

    CONSTRAINT chk_delivery_message_id
        CHECK (
            status <> 'SENT'
            OR fcm_message_id IS NOT NULL
        ),

    CONSTRAINT chk_delivery_raw_token_cleanup
        CHECK (
            status = 'QUEUED'
            OR raw_token IS NULL
        )
)
ENGINE = InnoDB
DEFAULT CHARACTER SET = utf8mb4
COLLATE = utf8mb4_0900_ai_ci;