-- Invoices and payments. An invoice can optionally trace back to the sales
-- order it was generated from, but invoice_items are its own copy (not a
-- live view of sales_order_items) so a later change to the order never
-- silently rewrites an already-issued invoice.
-- invoice_number is generated in application code (OrderNumberGenerator),
-- not a DB sequence, so numbering behaves identically on Postgres and the
-- H2 test database.

CREATE TABLE invoices (
    id             UUID PRIMARY KEY,
    invoice_number VARCHAR(20) NOT NULL,
    sales_order_id UUID REFERENCES sales_orders (id) ON DELETE SET NULL,
    customer_id    UUID NOT NULL REFERENCES customers (id) ON DELETE RESTRICT,
    status         VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
                       CHECK (status IN ('DRAFT', 'ISSUED', 'PAID', 'OVERDUE', 'CANCELLED')),
    issue_date     TIMESTAMPTZ,
    due_date       TIMESTAMPTZ,
    subtotal       NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (subtotal >= 0),
    tax            NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (tax >= 0),
    total          NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (total >= 0),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_invoices_invoice_number UNIQUE (invoice_number)
);
CREATE INDEX idx_invoices_customer_id ON invoices (customer_id);
CREATE INDEX idx_invoices_status ON invoices (status);
CREATE INDEX idx_invoices_sales_order_id ON invoices (sales_order_id);

CREATE TABLE invoice_items (
    id          UUID PRIMARY KEY,
    invoice_id  UUID NOT NULL REFERENCES invoices (id) ON DELETE CASCADE,
    description VARCHAR(500) NOT NULL,
    quantity    NUMERIC(14, 2) NOT NULL CHECK (quantity > 0),
    unit_price  NUMERIC(14, 2) NOT NULL CHECK (unit_price >= 0),
    line_total  NUMERIC(14, 2) NOT NULL CHECK (line_total >= 0),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_invoice_items_invoice_id ON invoice_items (invoice_id);

CREATE TABLE payments (
    id         UUID PRIMARY KEY,
    invoice_id UUID NOT NULL REFERENCES invoices (id) ON DELETE RESTRICT,
    amount     NUMERIC(14, 2) NOT NULL CHECK (amount > 0),
    method     VARCHAR(20) NOT NULL CHECK (method IN ('CASH', 'CARD', 'BANK_TRANSFER', 'OTHER')),
    reference  VARCHAR(255),
    paid_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_payments_invoice_id ON payments (invoice_id);
