-- Purchase orders. Receiving warehouse is fixed per order, mirroring
-- sales_orders' fixed shipping warehouse.
-- order_number is generated in application code (OrderNumberGenerator), not
-- a DB sequence, so numbering behaves identically on Postgres and the H2
-- test database.

CREATE TABLE purchase_orders (
    id           UUID PRIMARY KEY,
    order_number VARCHAR(20) NOT NULL,
    supplier_id  UUID NOT NULL REFERENCES suppliers (id) ON DELETE RESTRICT,
    warehouse_id UUID NOT NULL REFERENCES warehouses (id) ON DELETE RESTRICT,
    status       VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
                     CHECK (status IN ('DRAFT', 'SUBMITTED', 'APPROVED', 'ORDERED', 'RECEIVED', 'COMPLETED', 'CANCELLED')),
    order_date   TIMESTAMPTZ NOT NULL DEFAULT now(),
    notes        VARCHAR(1000),
    subtotal     NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (subtotal >= 0),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_purchase_orders_order_number UNIQUE (order_number)
);
CREATE INDEX idx_purchase_orders_supplier_id ON purchase_orders (supplier_id);
CREATE INDEX idx_purchase_orders_status ON purchase_orders (status);

CREATE TABLE purchase_order_items (
    id                 UUID PRIMARY KEY,
    purchase_order_id  UUID NOT NULL REFERENCES purchase_orders (id) ON DELETE CASCADE,
    product_id         UUID NOT NULL REFERENCES products (id) ON DELETE RESTRICT,
    quantity           NUMERIC(14, 2) NOT NULL CHECK (quantity > 0),
    unit_cost          NUMERIC(14, 2) NOT NULL CHECK (unit_cost >= 0),
    line_total         NUMERIC(14, 2) NOT NULL CHECK (line_total >= 0),
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_purchase_order_items_purchase_order_id ON purchase_order_items (purchase_order_id);
CREATE INDEX idx_purchase_order_items_product_id ON purchase_order_items (product_id);
