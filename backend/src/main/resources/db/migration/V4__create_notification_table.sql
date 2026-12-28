CREATE TABLE notification (
    id BIGINT NOT NULL AUTO_INCREMENT,

    user_id BIGINT NULL,

    template_id BIGINT NULL,

    variables JSON NOT NULL,

    rendered_title VARCHAR(65) NOT NULL,

    rendered_body VARCHAR(240) NOT NULL,

    rendered_link VARCHAR(2048) NULL,

    status VARCHAR(10) NOT NULL DEFAULT 'QUEUED',

    attempts INT NOT NULL DEFAULT 0,

    last_error TEXT NULL,

    created_at TIMESTAMP(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6),

    sent_at TIMESTAMP(6) NULL DEFAULT NULL,

    CONSTRAINT pk_notification
        PRIMARY KEY (id),

    CONSTRAINT fk_notification_user
        FOREIGN KEY (user_id)
        REFERENCES app_user(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_notification_template
        FOREIGN KEY (template_id)
        REFERENCES push_template(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_notification_status
        CHECK (status IN ('QUEUED', 'SENT', 'FAILED')),

    CONSTRAINT chk_notification_attempts
        CHECK (attempts >= 0),

    CONSTRAINT chk_notification_variables
        CHECK (JSON_TYPE(variables) = 'OBJECT'),

    CONSTRAINT chk_notification_title
        CHECK (CHAR_LENGTH(TRIM(rendered_title)) > 0),

    CONSTRAINT chk_notification_body
        CHECK (CHAR_LENGTH(TRIM(rendered_body)) > 0),

    CONSTRAINT chk_notification_sent_at
        CHECK (
            (status = 'SENT' AND sent_at IS NOT NULL)
            OR
            (status <> 'SENT' AND sent_at IS NULL)
        )
)
ENGINE = InnoDB
DEFAULT CHARACTER SET = utf8mb4
COLLATE = utf8mb4_0900_ai_ci;