-- Finance: expenses (spend management with an approval lifecycle) and the
-- transactions ledger. The ledger is append-only and populated exclusively
-- by application code as real money events happen (an invoice payment is
-- recorded, an expense is paid) - it is never manually entered, so it can
-- never drift from what actually happened.
-- expense_number is generated in application code (OrderNumberGenerator),
-- not a DB sequence - see V5's comment for why.

CREATE TABLE expenses (
    id             UUID PRIMARY KEY,
    expense_number VARCHAR(20) NOT NULL,
    category       VARCHAR(30) NOT NULL
                       CHECK (category IN (
                           'RENT', 'UTILITIES', 'SALARIES', 'TRAVEL',
                           'OFFICE_SUPPLIES', 'MARKETING', 'PROFESSIONAL_SERVICES', 'OTHER'
                       )),
    description    VARCHAR(500) NOT NULL,
    amount         NUMERIC(14, 2) NOT NULL CHECK (amount > 0),
    expense_date   DATE NOT NULL,
    status         VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
                       CHECK (status IN ('DRAFT', 'SUBMITTED', 'APPROVED', 'REJECTED', 'PAID', 'CANCELLED')),
    submitted_by   UUID REFERENCES users (id) ON DELETE SET NULL,
    approved_by    UUID REFERENCES users (id) ON DELETE SET NULL,
    paid_at        TIMESTAMPTZ,
    notes          VARCHAR(500),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_expenses_expense_number UNIQUE (expense_number)
);
CREATE INDEX idx_expenses_status ON expenses (status);
CREATE INDEX idx_expenses_category ON expenses (category);
CREATE INDEX idx_expenses_expense_date ON expenses (expense_date);

-- reference_type/reference_id point back at the row that caused this
-- transaction (e.g. 'INVOICE_PAYMENT' + a payments.id, or 'EXPENSE' + an
-- expenses.id) - a loose reference rather than a FK, since different
-- reference_types point at different tables.
CREATE TABLE transactions (
    id             UUID PRIMARY KEY,
    type           VARCHAR(20) NOT NULL CHECK (type IN ('INCOME', 'EXPENSE')),
    amount         NUMERIC(14, 2) NOT NULL CHECK (amount > 0),
    description    VARCHAR(500) NOT NULL,
    reference_type VARCHAR(30) NOT NULL,
    reference_id   UUID NOT NULL,
    occurred_at    TIMESTAMPTZ NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_transactions_type ON transactions (type);
CREATE INDEX idx_transactions_occurred_at ON transactions (occurred_at);
CREATE INDEX idx_transactions_reference ON transactions (reference_type, reference_id);
