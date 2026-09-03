-- Sales orders. Ship-from warehouse is fixed per order (no split shipments
-- in this phase) so stock reservation/fulfillment always has one target.
-- order_number is generated in application code (OrderNumberGenerator), not
-- a DB sequence, so numbering behaves identically on Postgres and the H2
-- test database.

CREATE TABLE sales_orders (
    id           UUID PRIMARY KEY,
    order_number VARCHAR(20) NOT NULL,
    customer_id  UUID NOT NULL REFERENCES customers (id) ON DELETE RESTRICT,
    warehouse_id UUID NOT NULL REFERENCES warehouses (id) ON DELETE RESTRICT,
    status       VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
                     CHECK (status IN ('DRAFT', 'CONFIRMED', 'PROCESSING', 'SHIPPED', 'DELIVERED', 'COMPLETED', 'CANCELLED')),
    order_date   TIMESTAMPTZ NOT NULL DEFAULT now(),
    notes        VARCHAR(1000),
    subtotal     NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (subtotal >= 0),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_sales_orders_order_number UNIQUE (order_number)
);
CREATE INDEX idx_sales_orders_customer_id ON sales_orders (customer_id);
CREATE INDEX idx_sales_orders_status ON sales_orders (status);

CREATE TABLE sales_order_items (
    id             UUID PRIMARY KEY,
    sales_order_id UUID NOT NULL REFERENCES sales_orders (id) ON DELETE CASCADE,
    product_id     UUID NOT NULL REFERENCES products (id) ON DELETE RESTRICT,
    quantity       NUMERIC(14, 2) NOT NULL CHECK (quantity > 0),
    unit_price     NUMERIC(14, 2) NOT NULL CHECK (unit_price >= 0),
    line_total     NUMERIC(14, 2) NOT NULL CHECK (line_total >= 0),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_sales_order_items_sales_order_id ON sales_order_items (sales_order_id);
CREATE INDEX idx_sales_order_items_product_id ON sales_order_items (product_id);
