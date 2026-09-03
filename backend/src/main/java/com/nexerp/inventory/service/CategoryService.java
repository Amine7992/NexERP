package com.nexerp.inventory.service;

import com.nexerp.audit.domain.AuditAction;
import com.nexerp.audit.service.AuditService;
import com.nexerp.common.exception.ApiException;
import com.nexerp.common.security.CurrentUser;
import com.nexerp.inventory.domain.Category;
import com.nexerp.inventory.repository.CategoryRepository;
import com.nexerp.inventory.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final AuditService auditService;

    public CategoryService(CategoryRepository categoryRepository, ProductRepository productRepository,
                            AuditService auditService) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<Category> list() {
        return categoryRepository.findByDeletedAtIsNull();
    }

    @Transactional(readOnly = true)
    public Category get(UUID id) {
        return categoryRepository.findById(id)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> ApiException.notFound("Category not found"));
    }

    public Category create(String name, String description, UUID parentId) {
        if (categoryRepository.existsByNameAndDeletedAtIsNull(name)) {
            throw ApiException.conflict("A category named '" + name + "' already exists");
        }
        Category parent = parentId == null ? null : get(parentId);
        Category saved = categoryRepository.save(new Category(name, description, parent));
        auditService.recordSuccess(CurrentUser.id().orElse(null), AuditAction.CATEGORY_CREATED, "Category",
                saved.getId().toString(), null);
        return saved;
    }

    public Category update(UUID id, String name, String description, UUID parentId) {
        Category category = get(id);
        if (parentId != null && parentId.equals(id)) {
            throw ApiException.badRequest("A category cannot be its own parent");
        }
        category.setName(name);
        category.setDescription(description);
        category.setParent(parentId == null ? null : get(parentId));
        auditService.recordSuccess(CurrentUser.id().orElse(null), AuditAction.CATEGORY_UPDATED, "Category",
                id.toString(), null);
        return category;
    }

    public void delete(UUID id) {
        Category category = get(id);
        if (!productRepository.findAll(
                (root, query, cb) -> cb.and(cb.equal(root.get("category").get("id"), id), cb.isNull(root.get("deletedAt")))
        ).isEmpty()) {
            throw ApiException.conflict("Cannot delete a category that still has products assigned to it");
        }
        category.markDeleted();
        auditService.recordSuccess(CurrentUser.id().orElse(null), AuditAction.CATEGORY_DELETED, "Category",
                id.toString(), null);
    }
}
