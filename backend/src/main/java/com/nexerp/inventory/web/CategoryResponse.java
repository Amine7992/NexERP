package com.nexerp.inventory.web;

import com.nexerp.inventory.domain.Category;

import java.util.UUID;

public record CategoryResponse(UUID id, String name, String description, UUID parentId) {
    public static CategoryResponse from(Category category) {
        return new CategoryResponse(category.getId(), category.getName(), category.getDescription(),
                category.getParent() == null ? null : category.getParent().getId());
    }
}
