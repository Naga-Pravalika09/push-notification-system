CREATE TABLE app_user (
    id BIGINT NOT NULL AUTO_INCREMENT,

    name VARCHAR(100) NOT NULL,

    email VARCHAR(255) NOT NULL,

    role VARCHAR(20) NOT NULL,

    created_at TIMESTAMP(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_app_user
        PRIMARY KEY (id),

    CONSTRAINT uk_app_user_email
        UNIQUE (email),

    CONSTRAINT chk_app_user_role
        CHECK (role IN ('USER', 'OPS', 'SUPPORT', 'SERVICE'))
)
ENGINE = InnoDB
DEFAULT CHARACTER SET = utf8mb4
COLLATE = utf8mb4_0900_ai_ci;