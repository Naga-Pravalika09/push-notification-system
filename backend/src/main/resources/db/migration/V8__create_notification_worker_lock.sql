-- A single global worker lock avoids SKIP LOCKED and stale sibling aggregation.
CREATE TABLE notification_worker_lock (
    id BIGINT NOT NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB;
INSERT INTO notification_worker_lock (id) VALUES (1);
