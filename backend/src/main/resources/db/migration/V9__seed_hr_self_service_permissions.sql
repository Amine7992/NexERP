-- Self-service permissions for the EMPLOYEE role, promised in V2's comment
-- ("EMPLOYEE's self-service permission set is added alongside the HR
-- module") now that the HR module exists. Kept in the 'hr' module so they
-- read naturally alongside hr.view/hr.create/hr.update.
--
-- V2's role grants already ran and are historical - they will not pick up
-- permission rows created here. Each role that should have these gets an
-- explicit grant below, mirroring V2's per-role logic exactly.

INSERT INTO permissions (id, code, module, description) VALUES
    (gen_random_uuid(), 'hr.self.view',    'hr', 'View your own employee profile and attendance history'),
    (gen_random_uuid(), 'hr.self.checkin', 'hr', 'Check yourself in/out for attendance');

-- SUPER_ADMIN: every permission that exists (mirrors V2).
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p
WHERE r.name = 'SUPER_ADMIN' AND p.code IN ('hr.self.view', 'hr.self.checkin');

-- ADMIN: every permission except role/permission management (mirrors V2).
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p
WHERE r.name = 'ADMIN' AND p.code IN ('hr.self.view', 'hr.self.checkin');

-- HR_MANAGER: full control of its own module (mirrors V2).
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p
WHERE r.name = 'HR_MANAGER' AND p.code IN ('hr.self.view', 'hr.self.checkin');

-- VIEWER: every *.view permission (mirrors V2) - checkin is a mutation, so
-- VIEWER does not get it.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p
WHERE r.name = 'VIEWER' AND p.code = 'hr.self.view';

-- EMPLOYEE: self-service only.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p
WHERE r.name = 'EMPLOYEE' AND p.code IN ('hr.self.view', 'hr.self.checkin');
