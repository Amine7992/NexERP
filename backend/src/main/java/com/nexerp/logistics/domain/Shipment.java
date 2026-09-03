package com.nexerp.logistics.domain;

import com.nexerp.common.entity.BaseEntity;
import com.nexerp.sales.domain.SalesOrder;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * The physical fulfillment record for a sales order - carrier, tracking
 * number, and delivery confirmation. Its items are a one-time snapshot of
 * the order's lines at creation time (see the migration comment for why),
 * so this entity never reaches back into SalesOrder after construction.
 */
@Entity
@Table(name = "shipments")
public class Shipment extends BaseEntity {

    @Column(name = "shipment_number", nullable = false, unique = true, length = 20)
    private String shipmentNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sales_order_id")
    private SalesOrder salesOrder;

    @Column(nullable = false, length = 150)
    private String carrier;

    @Column(name = "tracking_number", length = 100)
    private String trackingNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ShipmentStatus status = ShipmentStatus.PENDING;

    @Column(name = "shipped_at")
    private Instant shippedAt;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @Column(length = 500)
    private String notes;

    @OneToMany(mappedBy = "shipment", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("createdAt asc")
    private List<ShipmentItem> items = new ArrayList<>();

    protected Shipment() {
    }

    public Shipment(String shipmentNumber, SalesOrder salesOrder, String carrier, String trackingNumber, String notes) {
        this.shipmentNumber = shipmentNumber;
        this.salesOrder = salesOrder;
        this.carrier = carrier;
        this.trackingNumber = trackingNumber;
        this.notes = notes;
    }

    public void replaceItems(List<ShipmentItem> newItems) {
        this.items.clear();
        this.items.addAll(newItems);
    }

    public String getShipmentNumber() {
        return shipmentNumber;
    }

    public SalesOrder getSalesOrder() {
        return salesOrder;
    }

    public String getCarrier() {
        return carrier;
    }

    public String getTrackingNumber() {
        return trackingNumber;
    }

    public ShipmentStatus getStatus() {
        return status;
    }

    public void setStatus(ShipmentStatus status) {
        this.status = status;
    }

    public Instant getShippedAt() {
        return shippedAt;
    }

    public void setShippedAt(Instant shippedAt) {
        this.shippedAt = shippedAt;
    }

    public Instant getDeliveredAt() {
        return deliveredAt;
    }

    public void setDeliveredAt(Instant deliveredAt) {
        this.deliveredAt = deliveredAt;
    }

    public String getNotes() {
        return notes;
    }

    public List<ShipmentItem> getItems() {
        return items;
    }
}
