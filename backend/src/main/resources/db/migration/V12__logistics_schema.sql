-- Logistics: shipments track the physical fulfillment (carrier, tracking
-- number, delivery confirmation) of a sales order. This is deliberately a
-- separate action from SalesOrder.ship() (which already owns the stock
-- consequences of shipping) - a logistics user creates a shipment record
-- when goods are actually dispatched, mirroring how Invoice already
-- depends on Sales's public service rather than being triggered by it.
-- shipment_number is generated in application code (OrderNumberGenerator),
-- not a DB sequence - see V5's comment for why.

CREATE TABLE shipments (
    id              UUID PRIMARY KEY,
    shipment_number VARCHAR(20) NOT NULL,
    sales_order_id  UUID NOT NULL REFERENCES sales_orders (id) ON DELETE RESTRICT,
    carrier         VARCHAR(150) NOT NULL,
    tracking_number VARCHAR(100),
    status          VARCHAR(20) NOT NULL DEFAULT 'PENDING'
                        CHECK (status IN ('PENDING', 'IN_TRANSIT', 'DELIVERED', 'CANCELLED')),
    shipped_at      TIMESTAMPTZ,
    delivered_at    TIMESTAMPTZ,
    notes           VARCHAR(500),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_shipments_shipment_number UNIQUE (shipment_number)
);
CREATE INDEX idx_shipments_sales_order_id ON shipments (sales_order_id);
CREATE INDEX idx_shipments_status ON shipments (status);

-- A one-time copy of the sales order's lines at shipment-creation time
-- (not a live view), matching Invoice's "own copy" precedent for the same
-- reason: a later change to the order must never rewrite a shipment
-- that's already in transit or delivered.
CREATE TABLE shipment_items (
    id          UUID PRIMARY KEY,
    shipment_id UUID NOT NULL REFERENCES shipments (id) ON DELETE CASCADE,
    product_id  UUID NOT NULL REFERENCES products (id) ON DELETE RESTRICT,
    quantity    NUMERIC(14, 2) NOT NULL CHECK (quantity > 0),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_shipment_items_shipment_id ON shipment_items (shipment_id);
CREATE INDEX idx_shipment_items_product_id ON shipment_items (product_id);
