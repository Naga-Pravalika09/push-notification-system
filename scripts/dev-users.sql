-- Development users for local API testing
INSERT INTO app_user (id, name, email, role)
SELECT 42, 'Demo User', 'user42@example.com', 'USER'
WHERE NOT EXISTS (
    SELECT 1 FROM app_user WHERE id = 42
);

INSERT INTO app_user (id, name, email, role)
SELECT 43, 'Support Agent', 'support43@example.com', 'SUPPORT'
WHERE NOT EXISTS (
    SELECT 1 FROM app_user WHERE id = 43
);

INSERT INTO app_user (id, name, email, role)
SELECT 44, 'Order Service', 'service44@example.com', 'SERVICE'
WHERE NOT EXISTS (
    SELECT 1 FROM app_user WHERE id = 44
);

INSERT INTO app_user (id, name, email, role)
SELECT 45, 'Operations User', 'ops45@example.com', 'OPS'
WHERE NOT EXISTS (
    SELECT 1 FROM app_user WHERE id = 45
);

INSERT INTO app_user (id, name, email, role)
SELECT 46, 'No Device User', 'user46@example.com', 'USER'
WHERE NOT EXISTS (
    SELECT 1 FROM app_user WHERE id = 46
);