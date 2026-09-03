-- Production orders: manufacture a finished product by consuming component
-- stock. Mirrors sales_orders' lifecycle shape - plan (reserve components),
-- start (consume them), complete (stock in the finished product) - reusing
-- the same InventoryService that owns every other stock change in the
-- system. order_number is generated in application code
-- (OrderNumberGenerator), not a DB sequence - see V5's comment for why.

CREATE TABLE production_orders (
    id           UUID PRIMARY KEY,
    order_number VARCHAR(20) NOT NULL,
    product_id   UUID NOT NULL REFERENCES products (id) ON DELETE RESTRICT,
    warehouse_id UUID NOT NULL REFERENCES warehouses (id) ON DELETE RESTRICT,
    quantity     NUMERIC(14, 2) NOT NULL CHECK (quantity > 0),
    status       VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
                     CHECK (status IN ('DRAFT', 'PLANNED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')),
    start_date   DATE NOT NULL,
    end_date     DATE,
    notes        VARCHAR(1000),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_production_orders_order_number UNIQUE (order_number)
);
CREATE INDEX idx_production_orders_product_id ON production_orders (product_id);
CREATE INDEX idx_production_orders_warehouse_id ON production_orders (warehouse_id);
CREATE INDEX idx_production_orders_status ON production_orders (status);

-- The component/material lines this order consumes - a per-order bill of
-- materials rather than a separate persistent recipe entity, since nothing
-- in this phase needs to reuse a recipe across multiple orders yet.
CREATE TABLE production_order_items (
    id                  UUID PRIMARY KEY,
    production_order_id UUID NOT NULL REFERENCES production_orders (id) ON DELETE CASCADE,
    component_id        UUID NOT NULL REFERENCES products (id) ON DELETE RESTRICT,
    quantity_required   NUMERIC(14, 2) NOT NULL CHECK (quantity_required > 0),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_production_order_items_production_order_id ON production_order_items (production_order_id);
CREATE INDEX idx_production_order_items_component_id ON production_order_items (component_id);
