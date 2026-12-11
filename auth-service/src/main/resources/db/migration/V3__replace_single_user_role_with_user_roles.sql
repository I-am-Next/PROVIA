CREATE TABLE user_roles (
                            user_id UUID NOT NULL,
                            role VARCHAR(30) NOT NULL,

                            CONSTRAINT fk_user_roles_user
                                FOREIGN KEY (user_id)
                                    REFERENCES users (id)
                                    ON DELETE CASCADE,

                            CONSTRAINT uk_user_roles_user_role
                                UNIQUE (user_id, role),

                            CONSTRAINT chk_user_roles_role
                                CHECK (role IN ('USER', 'PROVIDER', 'ADMIN'))
);

-- Preserve every existing role.
INSERT INTO user_roles (user_id, role)
SELECT id, role
FROM users;

-- Existing provider accounts must also retain customer capability.
INSERT INTO user_roles (user_id, role)
SELECT id, 'USER'
FROM users
WHERE role = 'PROVIDER'
    ON CONFLICT (user_id, role) DO NOTHING;

-- The new entity mapping now reads roles from user_roles.
ALTER TABLE users
DROP CONSTRAINT IF EXISTS users_role_check;

ALTER TABLE users
DROP COLUMN role;