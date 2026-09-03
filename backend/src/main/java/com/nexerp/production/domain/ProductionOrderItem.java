package com.nexerp.production.domain;

import com.nexerp.inventory.domain.Product;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * One component/material line a production order consumes - fixed once
 * created, see SalesOrderItem for why this has no updated_at column.
 */
@Entity
@Table(name = "production_order_items")
public class ProductionOrderItem {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "production_order_id")
    private ProductionOrder productionOrder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "component_id")
    private Product component;

    @Column(name = "quantity_required", nullable = false, precision = 14, scale = 2)
    private BigDecimal quantityRequired;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ProductionOrderItem() {
    }

    public ProductionOrderItem(ProductionOrder productionOrder, Product component, BigDecimal quantityRequired) {
        this.productionOrder = productionOrder;
        this.component = component;
        this.quantityRequired = quantityRequired;
    }

    public UUID getId() {
        return id;
    }

    public ProductionOrder getProductionOrder() {
        return productionOrder;
    }

    public Product getComponent() {
        return component;
    }

    public BigDecimal getQuantityRequired() {
        return quantityRequired;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
