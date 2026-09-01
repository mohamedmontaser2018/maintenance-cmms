-- Seed roles, permissions, role-permission mappings, and starter users.
-- Passwords are BCrypt hashes (strength 10) of the plaintext noted per user;
-- these are seed/demo credentials only, not meant for production use.

INSERT INTO roles (name, description) VALUES
    ('ADMIN', 'Full system access, user and role management'),
    ('DISPATCHER', 'Web: schedules PM, assigns and manages work orders'),
    ('TECHNICIAN', 'Mobile: executes assigned work orders, offline-capable'),
    ('VIEWER', 'Read-only access');

INSERT INTO permissions (code, description) VALUES
    ('USER_MANAGE', 'Create/update/deactivate users and role assignments'),
    ('ASSET_MANAGE', 'Create/update assets, categories, locations, meters'),
    ('PROGRAM_MANAGE', 'Create/update maintenance programs and schedules'),
    ('WORK_ORDER_MANAGE', 'Create/update/assign work orders'),
    ('WORK_ORDER_EXECUTE', 'Record labor, materials, meter readings, complete work orders'),
    ('SYNC_PUSH', 'Push offline-queued changes via the mobile sync endpoint'),
    ('REPORT_VIEW', 'View maintenance cost and reliability reports'),
    ('AUDIT_VIEW', 'View audit log and sync conflict history');

INSERT INTO role_permissions (role_id, permission_id)
SELECT (SELECT id FROM roles WHERE name = 'ADMIN'), id FROM permissions;

INSERT INTO role_permissions (role_id, permission_id)
SELECT (SELECT id FROM roles WHERE name = 'DISPATCHER'), id
FROM permissions WHERE code IN ('ASSET_MANAGE','PROGRAM_MANAGE','WORK_ORDER_MANAGE','REPORT_VIEW','AUDIT_VIEW');

INSERT INTO role_permissions (role_id, permission_id)
SELECT (SELECT id FROM roles WHERE name = 'TECHNICIAN'), id
FROM permissions WHERE code IN ('WORK_ORDER_EXECUTE','SYNC_PUSH');

INSERT INTO role_permissions (role_id, permission_id)
SELECT (SELECT id FROM roles WHERE name = 'VIEWER'), id
FROM permissions WHERE code IN ('REPORT_VIEW','AUDIT_VIEW');

-- admin / Admin@123, dispatcher1 / Manager@123, tech1 & tech2 / Member@123
INSERT INTO users (username, email, password_hash, full_name, active) VALUES
    ('admin', 'admin@cmms.local', '$2a$10$ByCLLzftTCOT6LGax1i8ve.VhJrXY.62kPWnNLkmEDTC/VmaQY4wi', 'System Administrator', TRUE),
    ('dispatcher1', 'dispatcher1@cmms.local', '$2a$10$t7Nwb4MEHR9NwKrqlOOojeQe4zAcqGDnyuW5Mj6gIifrFu9EPMmNC', 'Dana Dispatcher', TRUE),
    ('tech1', 'tech1@cmms.local', '$2a$10$NxCpJu3arJnw5f666Xp.quKSngxLByJKaYHg/cemfKWzwCHW/NFvS', 'Tariq Technician', TRUE),
    ('tech2', 'tech2@cmms.local', '$2a$10$NxCpJu3arJnw5f666Xp.quKSngxLByJKaYHg/cemfKWzwCHW/NFvS', 'Tina Technician', TRUE);

INSERT INTO user_roles (user_id, role_id)
SELECT (SELECT id FROM users WHERE username = 'admin'), (SELECT id FROM roles WHERE name = 'ADMIN');
INSERT INTO user_roles (user_id, role_id)
SELECT (SELECT id FROM users WHERE username = 'dispatcher1'), (SELECT id FROM roles WHERE name = 'DISPATCHER');
INSERT INTO user_roles (user_id, role_id)
SELECT (SELECT id FROM users WHERE username = 'tech1'), (SELECT id FROM roles WHERE name = 'TECHNICIAN');
INSERT INTO user_roles (user_id, role_id)
SELECT (SELECT id FROM users WHERE username = 'tech2'), (SELECT id FROM roles WHERE name = 'TECHNICIAN');
