-- Link Firebase identities to existing application users.
ALTER TABLE app_user
ADD COLUMN firebase_uid VARCHAR(128)
CHARACTER SET utf8mb4
COLLATE utf8mb4_bin NULL;

-- Prevent multiple accounts from sharing a Firebase identity.
ALTER TABLE app_user
ADD CONSTRAINT uk_app_user_firebase_uid
UNIQUE (firebase_uid);