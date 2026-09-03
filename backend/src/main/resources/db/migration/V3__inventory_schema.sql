-- Inventory core: categories, products, warehouses, stock levels and the
-- append-only movement log that is the single source of truth for how
-- quantity_on_hand ever changed.

CREATE TABLE categories (
    id          UUID PRIMARY KEY,
    name        VARCHAR(150) NOT NULL,
    description VARCHAR(500),
    parent_id   UUID REFERENCES categories (id) ON DELETE SET NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at  TIMESTAMPTZ,
    CONSTRAINT uq_categories_name UNIQUE (name)
);
CREATE INDEX idx_categories_parent_id ON categories (parent_id);

CREATE TABLE products (
    id             UUID PRIMARY KEY,
    sku            VARCHAR(50) NOT NULL,
    name           VARCHAR(200) NOT NULL,
    description    VARCHAR(1000),
    category_id    UUID REFERENCES categories (id) ON DELETE SET NULL,
    unit_of_measure VARCHAR(20) NOT NULL DEFAULT 'unit',
    cost_price     NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (cost_price >= 0),
    unit_price     NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (unit_price >= 0),
    reorder_point  INT NOT NULL DEFAULT 0 CHECK (reorder_point >= 0),
    status         VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'DISCONTINUED')),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at     TIMESTAMPTZ,
    CONSTRAINT uq_products_sku UNIQUE (sku)
);
CREATE INDEX idx_products_category_id ON products (category_id);
CREATE INDEX idx_products_status ON products (status);

CREATE TABLE warehouses (
    id         UUID PRIMARY KEY,
    name       VARCHAR(150) NOT NULL,
    code       VARCHAR(20) NOT NULL,
    address    VARCHAR(500),
    is_active  BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_warehouses_code UNIQUE (code)
);

-- Current stock level per product/warehouse. This is a materialized,
-- always-consistent projection maintained exclusively by InventoryService
-- as it applies movements - never written to directly from a controller.
CREATE TABLE inventory (
    id                 UUID PRIMARY KEY,
    product_id         UUID NOT NULL REFERENCES products (id) ON DELETE CASCADE,
    warehouse_id       UUID NOT NULL REFERENCES warehouses (id) ON DELETE CASCADE,
    quantity_on_hand   NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (quantity_on_hand >= 0),
    quantity_reserved  NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (quantity_reserved >= 0),
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_inventory_product_warehouse UNIQUE (product_id, warehouse_id),
    CONSTRAINT ck_inventory_reserved_within_on_hand CHECK (quantity_reserved <= quantity_on_hand)
);
CREATE INDEX idx_inventory_product_id ON inventory (product_id);
CREATE INDEX idx_inventory_warehouse_id ON inventory (warehouse_id);

-- Append-only ledger: every stock change is a row here, and quantity_on_hand
-- above is always derivable by replaying these. A transfer is two rows
-- (OUT then IN) sharing the same transfer_group_id.
CREATE TABLE inventory_movements (
    id                UUID PRIMARY KEY,
    product_id        UUID NOT NULL REFERENCES products (id) ON DELETE RESTRICT,
    warehouse_id      UUID NOT NULL REFERENCES warehouses (id) ON DELETE RESTRICT,
    movement_type     VARCHAR(20) NOT NULL
                          CHECK (movement_type IN (
                              'STOCK_IN', 'STOCK_OUT', 'TRANSFER_OUT', 'TRANSFER_IN',
                              'ADJUSTMENT_INCREASE', 'ADJUSTMENT_DECREASE',
                              'RESERVATION', 'RESERVATION_RELEASE'
                          )),
    quantity          NUMERIC(14, 2) NOT NULL CHECK (quantity > 0),
    transfer_group_id UUID,
    reason            VARCHAR(255),
    performed_by      UUID REFERENCES users (id) ON DELETE SET NULL,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_inventory_movements_product_id ON inventory_movements (product_id);
CREATE INDEX idx_inventory_movements_warehouse_id ON inventory_movements (warehouse_id);
CREATE INDEX idx_inventory_movements_created_at ON inventory_movements (created_at);
