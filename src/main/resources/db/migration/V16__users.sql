ALTER TABLE users ADD COLUMN image_id BIGINT UNIQUE REFERENCES images (id) ON DELETE SET NULL;

-- The owner is the main administrator, the only one who chooses the other administrators.
ALTER TABLE roles DROP CONSTRAINT roles_name_check;
ALTER TABLE roles ADD CONSTRAINT roles_name_check CHECK (name IN ('OWNER', 'ADMIN', 'USER'));
INSERT INTO roles (name) VALUES ('OWNER');

-- It is Nimakel. On a copy of the site without that account it is the first administrator.
WITH owner AS (
    SELECT u.id FROM users u
    WHERE upper(u.login) = 'NIMAKEL' OR EXISTS (
        SELECT 1 FROM users_roles ur JOIN roles r ON r.id = ur.role_id
        WHERE ur.user_id = u.id AND r.name = 'ADMIN')
    ORDER BY upper(u.login) = 'NIMAKEL' DESC, u.id
    LIMIT 1
)
INSERT INTO users_roles (user_id, role_id)
SELECT owner.id, roles.id FROM owner, roles WHERE roles.name IN ('OWNER', 'ADMIN')
ON CONFLICT DO NOTHING;
