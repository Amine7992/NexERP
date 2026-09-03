package com.nexerp.inventory.web;

import com.nexerp.inventory.domain.Warehouse;

import java.util.UUID;

public record WarehouseResponse(UUID id, String name, String code, String address, boolean active) {
    public static WarehouseResponse from(Warehouse warehouse) {
        return new WarehouseResponse(warehouse.getId(), warehouse.getName(), warehouse.getCode(),
                warehouse.getAddress(), warehouse.isActive());
    }
}
