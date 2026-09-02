-- Reference data: the fixed set of granular permissions and the default
-- system roles that map to them. This is reference/config data (not demo
-- business data), which is why it lives in a migration rather than a seeder.

INSERT INTO permissions (id, code, module, description) VALUES
    (gen_random_uuid(), 'users.view',        'users',       'View user accounts'),
    (gen_random_uuid(), 'users.create',      'users',       'Create user accounts'),
    (gen_random_uuid(), 'users.update',      'users',       'Update user accounts'),
    (gen_random_uuid(), 'users.delete',      'users',       'Deactivate/delete user accounts'),

    (gen_random_uuid(), 'roles.view',        'roles',       'View roles'),
    (gen_random_uuid(), 'roles.manage',      'roles',       'Create/update roles and their permissions'),

    (gen_random_uuid(), 'permissions.view',  'permissions', 'View the permission catalog'),

    (gen_random_uuid(), 'audit.view',        'audit',       'View audit logs'),
    (gen_random_uuid(), 'security.view',     'security',    'View the security center (sessions, security events)'),

    (gen_random_uuid(), 'hr.view',           'hr',          'View HR data (employees, departments)'),
    (gen_random_uuid(), 'hr.create',         'hr',          'Create HR records'),
    (gen_random_uuid(), 'hr.update',         'hr',          'Update HR records'),

    (gen_random_uuid(), 'inventory.view',    'inventory',   'View products, warehouses and stock'),
    (gen_random_uuid(), 'inventory.create',  'inventory',   'Create products/warehouses'),
    (gen_random_uuid(), 'inventory.update',  'inventory',   'Update products/warehouses/stock'),
    (gen_random_uuid(), 'inventory.delete',  'inventory',   'Delete products/warehouses'),

    (gen_random_uuid(), 'sales.view',        'sales',       'View customers and sales orders'),
    (gen_random_uuid(), 'sales.create',      'sales',       'Create sales orders'),
    (gen_random_uuid(), 'sales.update',      'sales',       'Update sales orders'),
    (gen_random_uuid(), 'sales.cancel',      'sales',       'Cancel sales orders'),

    (gen_random_uuid(), 'purchases.view',    'purchases',   'View suppliers and purchase orders'),
    (gen_random_uuid(), 'purchases.create',  'purchases',   'Create purchase orders'),
    (gen_random_uuid(), 'purchases.update',  'purchases',   'Update purchase orders'),
    (gen_random_uuid(), 'purchases.approve', 'purchases',   'Approve purchase orders'),

    (gen_random_uuid(), 'finance.view',      'finance',     'View invoices, payments and financial reports'),
    (gen_random_uuid(), 'finance.create',    'finance',     'Create invoices/payments/expenses'),
    (gen_random_uuid(), 'finance.export',    'finance',     'Export financial data'),

    (gen_random_uuid(), 'production.view',   'production',  'View production orders'),
    (gen_random_uuid(), 'production.create', 'production',  'Create production orders'),
    (gen_random_uuid(), 'production.update', 'production',  'Update production orders'),

    (gen_random_uuid(), 'logistics.view',    'logistics',   'View shipments'),
    (gen_random_uuid(), 'logistics.create',  'logistics',   'Create shipments'),
    (gen_random_uuid(), 'logistics.update',  'logistics',   'Update shipment status');

INSERT INTO roles (id, name, description, is_system) VALUES
    (gen_random_uuid(), 'SUPER_ADMIN',       'Full unrestricted access to every module, including role and permission management', true),
    (gen_random_uuid(), 'ADMIN',             'Administrative access to all business modules (not role/permission management)', true),
    (gen_random_uuid(), 'HR_MANAGER',        'Manages the HR module', true),
    (gen_random_uuid(), 'SALES_MANAGER',     'Manages the sales module', true),
    (gen_random_uuid(), 'PURCHASE_MANAGER',  'Manages the purchasing module', true),
    (gen_random_uuid(), 'INVENTORY_MANAGER', 'Manages the inventory module', true),
    (gen_random_uuid(), 'FINANCE_MANAGER',   'Manages the finance module', true),
    (gen_random_uuid(), 'PRODUCTION_MANAGER','Manages the production module', true),
    (gen_random_uuid(), 'EMPLOYEE',          'Standard employee, self-service access only', true),
    (gen_random_uuid(), 'VIEWER',            'Read-only access across modules', true);

-- SUPER_ADMIN: every permission that exists.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p
WHERE r.name = 'SUPER_ADMIN';

-- ADMIN: every permission except role/permission management.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p
WHERE r.name = 'ADMIN' AND p.module NOT IN ('roles', 'permissions');

-- Module managers: full control of their own module plus its view permission.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p
WHERE (r.name = 'HR_MANAGER' AND p.module = 'hr')
   OR (r.name = 'SALES_MANAGER' AND p.module = 'sales')
   OR (r.name = 'PURCHASE_MANAGER' AND p.module = 'purchases')
   OR (r.name = 'INVENTORY_MANAGER' AND p.module = 'inventory')
   OR (r.name = 'FINANCE_MANAGER' AND p.module = 'finance')
   OR (r.name = 'PRODUCTION_MANAGER' AND p.module = 'production');

-- VIEWER: every *.view permission, no mutations.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p
WHERE r.name = 'VIEWER' AND p.code LIKE '%.view';

-- EMPLOYEE is intentionally left without module permissions here; its
-- self-service permission set is added alongside the HR module (Phase 5).
