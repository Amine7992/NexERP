package com.nexerp.inventory.domain;

import com.nexerp.common.entity.BaseEntity;
import com.nexerp.common.exception.ApiException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/**
 * The current stock level for one product at one warehouse. Never written
 * to directly - InventoryService is the only caller that mutates these
 * quantities, always alongside an InventoryMovement row, so the movement
 * ledger and this materialized level can never drift apart.
 */
@Entity
@Table(name = "inventory")
public class Inventory extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "warehouse_id")
    private Warehouse warehouse;

    @Column(name = "quantity_on_hand", nullable = false, precision = 14, scale = 2)
    private BigDecimal quantityOnHand = BigDecimal.ZERO;

    @Column(name = "quantity_reserved", nullable = false, precision = 14, scale = 2)
    private BigDecimal quantityReserved = BigDecimal.ZERO;

    protected Inventory() {
    }

    public Inventory(Product product, Warehouse warehouse) {
        this.product = product;
        this.warehouse = warehouse;
    }

    public BigDecimal getAvailable() {
        return quantityOnHand.subtract(quantityReserved);
    }

    public void increaseOnHand(BigDecimal quantity) {
        this.quantityOnHand = this.quantityOnHand.add(quantity);
    }

    public void decreaseOnHand(BigDecimal quantity) {
        BigDecimal newOnHand = this.quantityOnHand.subtract(quantity);
        if (newOnHand.signum() < 0) {
            throw ApiException.conflict("Insufficient stock on hand");
        }
        if (newOnHand.compareTo(this.quantityReserved) < 0) {
            throw ApiException.conflict("Cannot remove stock that is currently reserved");
        }
        this.quantityOnHand = newOnHand;
    }

    public void increaseReserved(BigDecimal quantity) {
        if (getAvailable().compareTo(quantity) < 0) {
            throw ApiException.conflict("Insufficient available stock to reserve");
        }
        this.quantityReserved = this.quantityReserved.add(quantity);
    }

    public void decreaseReserved(BigDecimal quantity) {
        BigDecimal newReserved = this.quantityReserved.subtract(quantity);
        if (newReserved.signum() < 0) {
            throw ApiException.conflict("Cannot release more than is currently reserved");
        }
        this.quantityReserved = newReserved;
    }

    public Product getProduct() {
        return product;
    }

    public Warehouse getWarehouse() {
        return warehouse;
    }

    public BigDecimal getQuantityOnHand() {
        return quantityOnHand;
    }

    public BigDecimal getQuantityReserved() {
        return quantityReserved;
    }
}
