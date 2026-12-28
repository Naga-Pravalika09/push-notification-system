CREATE TABLE push_template (
    id BIGINT NOT NULL AUTO_INCREMENT,

    name VARCHAR(100) NOT NULL,

    title VARCHAR(500) NOT NULL,

    body TEXT NOT NULL,

    link_url VARCHAR(2048) NULL,

    created_at TIMESTAMP(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6),

    updated_at TIMESTAMP(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,

    CONSTRAINT pk_push_template
        PRIMARY KEY (id),

    CONSTRAINT uk_push_template_name
        UNIQUE (name),

    CONSTRAINT chk_push_template_name
        CHECK (CHAR_LENGTH(TRIM(name)) > 0),

    CONSTRAINT chk_push_template_title
        CHECK (CHAR_LENGTH(TRIM(title)) > 0),

    CONSTRAINT chk_push_template_body
        CHECK (CHAR_LENGTH(TRIM(body)) > 0),

    CONSTRAINT chk_push_template_deleted
        CHECK (is_deleted IN (0, 1))
)
ENGINE = InnoDB
DEFAULT CHARACTER SET = utf8mb4
COLLATE = utf8mb4_0900_ai_ci;