package com.nexerp.production.domain;

import com.nexerp.common.entity.BaseEntity;
import com.nexerp.inventory.domain.Product;
import com.nexerp.inventory.domain.Warehouse;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Manufactures `quantity` of `product` at `warehouse` by consuming the
 * component lines below. Items are only mutable while DRAFT - once
 * planned, component stock is reserved against them and later actions
 * (start/cancel) walk the same item list, so replacing it after that
 * point would desync stock (mirrors SalesOrder for the same reason).
 */
@Entity
@Table(name = "production_orders")
public class ProductionOrder extends BaseEntity {

    @Column(name = "order_number", nullable = false, unique = true, length = 20)
    private String orderNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "warehouse_id")
    private Warehouse warehouse;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProductionOrderStatus status = ProductionOrderStatus.DRAFT;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(length = 1000)
    private String notes;

    @OneToMany(mappedBy = "productionOrder", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("createdAt asc")
    private List<ProductionOrderItem> items = new ArrayList<>();

    protected ProductionOrder() {
    }

    public ProductionOrder(String orderNumber, Product product, Warehouse warehouse, BigDecimal quantity,
                            LocalDate startDate, String notes) {
        this.orderNumber = orderNumber;
        this.product = product;
        this.warehouse = warehouse;
        this.quantity = quantity;
        this.startDate = startDate;
        this.notes = notes;
    }

    public void replaceItems(List<ProductionOrderItem> newItems) {
        this.items.clear();
        this.items.addAll(newItems);
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public Product getProduct() {
        return product;
    }

    public Warehouse getWarehouse() {
        return warehouse;
    }

    public void setWarehouse(Warehouse warehouse) {
        this.warehouse = warehouse;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }

    public ProductionOrderStatus getStatus() {
        return status;
    }

    public void setStatus(ProductionOrderStatus status) {
        this.status = status;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public List<ProductionOrderItem> getItems() {
        return items;
    }
}
