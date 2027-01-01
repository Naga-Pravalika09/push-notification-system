-- Install the replacement constraint before dropping the old one.
ALTER TABLE push_template ADD COLUMN active_name VARCHAR(100)
    GENERATED ALWAYS AS (CASE WHEN is_deleted = FALSE THEN name ELSE NULL END) VIRTUAL;
CREATE UNIQUE INDEX uk_push_template_active_name ON push_template(active_name);
ALTER TABLE push_template DROP INDEX uk_push_template_name;

