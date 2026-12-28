CREATE TABLE device (
    id BIGINT NOT NULL AUTO_INCREMENT,

    user_id BIGINT NOT NULL,

    token VARCHAR(2048)
        CHARACTER SET ascii
        COLLATE ascii_bin
        NOT NULL,

    platform VARCHAR(10) NOT NULL,

    created_at TIMESTAMP(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6),

    last_seen_at TIMESTAMP(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_device
        PRIMARY KEY (id),

    CONSTRAINT uk_device_token
        UNIQUE (token),

    CONSTRAINT fk_device_user
        FOREIGN KEY (user_id)
        REFERENCES app_user(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_device_platform
        CHECK (platform IN ('WEB', 'ANDROID', 'IOS')),

    CONSTRAINT chk_device_token
        CHECK (CHAR_LENGTH(TRIM(token)) > 0)
)
ENGINE = InnoDB
DEFAULT CHARACTER SET = utf8mb4
COLLATE = utf8mb4_0900_ai_ci;