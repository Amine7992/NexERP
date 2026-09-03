package com.nexerp.inventory.service;

import com.nexerp.audit.domain.AuditAction;
import com.nexerp.audit.service.AuditService;
import com.nexerp.common.exception.ApiException;
import com.nexerp.common.security.CurrentUser;
import com.nexerp.inventory.domain.Category;
import com.nexerp.inventory.domain.Product;
import com.nexerp.inventory.domain.ProductStatus;
import com.nexerp.inventory.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@Transactional
public class ProductService {

    private static final Specification<Product> NOT_DELETED =
            (root, query, cb) -> cb.isNull(root.get("deletedAt"));

    private final ProductRepository productRepository;
    private final CategoryService categoryService;
    private final AuditService auditService;

    public ProductService(ProductRepository productRepository, CategoryService categoryService,
                           AuditService auditService) {
        this.productRepository = productRepository;
        this.categoryService = categoryService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<Product> list(String search, UUID categoryId, ProductStatus status, Pageable pageable) {
        Specification<Product> spec = Specification.allOf(
                NOT_DELETED,
                categoryId == null ? null : (root, query, cb) -> cb.equal(root.get("category").get("id"), categoryId),
                status == null ? null : (root, query, cb) -> cb.equal(root.get("status"), status),
                (search == null || search.isBlank()) ? null : (root, query, cb) -> {
                    String like = "%" + search.toLowerCase() + "%";
                    return cb.or(cb.like(cb.lower(root.get("name")), like), cb.like(cb.lower(root.get("sku")), like));
                }
        );
        Page<Product> page = productRepository.findAll(spec, pageable);
        productRepository.findAllWithCategoryByIdIn(page.getContent().stream().map(Product::getId).toList());
        return page;
    }

    @Transactional(readOnly = true)
    public Product get(UUID id) {
        return productRepository.findByIdWithCategory(id)
                .filter(p -> !p.isDeleted())
                .orElseThrow(() -> ApiException.notFound("Product not found"));
    }

    public Product create(String sku, String name, String description, UUID categoryId, String unitOfMeasure,
                           BigDecimal costPrice, BigDecimal unitPrice, int reorderPoint) {
        if (productRepository.existsBySkuAndDeletedAtIsNull(sku)) {
            throw ApiException.conflict("A product with SKU '" + sku + "' already exists");
        }
        Category category = categoryId == null ? null : categoryService.get(categoryId);
        Product saved = productRepository.save(
                new Product(sku, name, description, category, unitOfMeasure, costPrice, unitPrice, reorderPoint));
        auditService.recordSuccess(CurrentUser.id().orElse(null), AuditAction.PRODUCT_CREATED, "Product",
                saved.getId().toString(), null);
        return saved;
    }

    public Product update(UUID id, String name, String description, UUID categoryId, String unitOfMeasure,
                           BigDecimal costPrice, BigDecimal unitPrice, int reorderPoint, ProductStatus status) {
        Product product = get(id);
        product.setName(name);
        product.setDescription(description);
        product.setCategory(categoryId == null ? null : categoryService.get(categoryId));
        product.setUnitOfMeasure(unitOfMeasure);
        product.setCostPrice(costPrice);
        product.setUnitPrice(unitPrice);
        product.setReorderPoint(reorderPoint);
        product.setStatus(status);
        auditService.recordSuccess(CurrentUser.id().orElse(null), AuditAction.PRODUCT_UPDATED, "Product",
                id.toString(), null);
        return product;
    }

    public void delete(UUID id) {
        Product product = get(id);
        product.markDeleted();
        auditService.recordSuccess(CurrentUser.id().orElse(null), AuditAction.PRODUCT_DELETED, "Product",
                id.toString(), null);
    }
}
