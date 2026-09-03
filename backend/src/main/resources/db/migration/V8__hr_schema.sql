-- HR core: departments, positions, employees and daily attendance records.
-- employee_number is generated in application code (OrderNumberGenerator),
-- not a DB sequence - see V5's comment for why.

CREATE TABLE departments (
    id          UUID PRIMARY KEY,
    name        VARCHAR(150) NOT NULL,
    description VARCHAR(500),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_departments_name UNIQUE (name)
);

CREATE TABLE positions (
    id            UUID PRIMARY KEY,
    title         VARCHAR(150) NOT NULL,
    department_id UUID REFERENCES departments (id) ON DELETE SET NULL,
    description   VARCHAR(500),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_positions_department_id ON positions (department_id);

-- user_id optionally links an employee to the login account they use for
-- self-service (checking their own attendance in/out, viewing their own
-- profile) - not every employee needs system access, so it's nullable.
CREATE TABLE employees (
    id               UUID PRIMARY KEY,
    employee_number  VARCHAR(20) NOT NULL,
    first_name       VARCHAR(100) NOT NULL,
    last_name        VARCHAR(100) NOT NULL,
    email            VARCHAR(255),
    phone            VARCHAR(50),
    department_id    UUID REFERENCES departments (id) ON DELETE SET NULL,
    position_id      UUID REFERENCES positions (id) ON DELETE SET NULL,
    user_id          UUID REFERENCES users (id) ON DELETE SET NULL,
    hire_date        DATE NOT NULL,
    termination_date DATE,
    status           VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
                         CHECK (status IN ('ACTIVE', 'ON_LEAVE', 'TERMINATED')),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at       TIMESTAMPTZ,
    CONSTRAINT uq_employees_employee_number UNIQUE (employee_number),
    CONSTRAINT uq_employees_user_id UNIQUE (user_id)
);
CREATE INDEX idx_employees_department_id ON employees (department_id);
CREATE INDEX idx_employees_position_id ON employees (position_id);
CREATE INDEX idx_employees_status ON employees (status);

-- One row per employee per work date - checking in creates it, checking
-- out (or an HR correction) updates it, so this is a materialized daily
-- record rather than an append-only ledger.
CREATE TABLE attendance_records (
    id          UUID PRIMARY KEY,
    employee_id UUID NOT NULL REFERENCES employees (id) ON DELETE CASCADE,
    work_date   DATE NOT NULL,
    status      VARCHAR(20) NOT NULL CHECK (status IN ('PRESENT', 'ABSENT', 'ON_LEAVE', 'HALF_DAY')),
    check_in    TIMESTAMPTZ,
    check_out   TIMESTAMPTZ,
    notes       VARCHAR(500),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_attendance_employee_date UNIQUE (employee_id, work_date)
);
CREATE INDEX idx_attendance_employee_id ON attendance_records (employee_id);
CREATE INDEX idx_attendance_work_date ON attendance_records (work_date);
