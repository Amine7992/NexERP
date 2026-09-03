-- Notifications: a real per-user inbox, written only by genuine triggers
-- (an expense the user submitted was approved/rejected, an employee
-- profile was linked to their account) - never seeded or fabricated.
-- read_at doubles as the read flag (null = unread) and the read timestamp.

CREATE TABLE notifications (
    id         UUID PRIMARY KEY,
    user_id    UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    type       VARCHAR(30) NOT NULL
                   CHECK (type IN ('EXPENSE_APPROVED', 'EXPENSE_REJECTED', 'EMPLOYEE_ACCOUNT_LINKED')),
    title      VARCHAR(200) NOT NULL,
    message    VARCHAR(500) NOT NULL,
    link       VARCHAR(255),
    read_at    TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_notifications_user_id ON notifications (user_id);
CREATE INDEX idx_notifications_user_id_read_at ON notifications (user_id, read_at);
