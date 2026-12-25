package com.techstore.productservice.repository;

import com.techstore.productservice.entity.Product;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public final class ProductSpecification {

    private ProductSpecification() {}

    public static Specification<Product> withFilters(
            String search,
            String categorySlug,
            String brand,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Boolean inStockOnly,
            Boolean specialOfferOnly,
            boolean activeOnly
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (activeOnly) {
                predicates.add(cb.isTrue(root.get("active")));
            }

            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                    cb.like(cb.lower(root.get("name")), pattern),
                    cb.like(cb.lower(root.get("brand")), pattern),
                    cb.like(cb.lower(root.get("sku")), pattern),
                    cb.like(cb.lower(root.get("shortDescription")), pattern),
                    cb.like(cb.lower(root.get("category").get("name")), pattern)
                ));
            }

            if (categorySlug != null && !categorySlug.isBlank() && !"all".equalsIgnoreCase(categorySlug)) {
                predicates.add(cb.equal(cb.lower(root.get("category").get("slug")), categorySlug.trim().toLowerCase()));
            }

            if (brand != null && !brand.isBlank() && !"all".equalsIgnoreCase(brand)) {
                predicates.add(cb.equal(cb.lower(root.get("brand")), brand.trim().toLowerCase()));
            }

            if (minPrice != null) {
                predicates.add(cb.greaterThanOrEqualTo(
                    cb.coalesce(root.get("discountPrice"), root.get("price")),
                    minPrice
                ));
            }

            if (maxPrice != null) {
                predicates.add(cb.lessThanOrEqualTo(
                    cb.coalesce(root.get("discountPrice"), root.get("price")),
                    maxPrice
                ));
            }

            if (Boolean.TRUE.equals(inStockOnly)) {
                predicates.add(cb.greaterThan(root.get("stockQuantity"), 0));
            }

            if (Boolean.TRUE.equals(specialOfferOnly)) {
                predicates.add(cb.or(
                    cb.isTrue(root.get("specialOffer")),
                    cb.and(
                        cb.isNotNull(root.get("discountPrice")),
                        cb.lessThan(root.get("discountPrice"), root.get("price"))
                    )
                ));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
