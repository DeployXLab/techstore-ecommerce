package com.techstore.productservice.service.impl;

import com.techstore.productservice.dto.request.InventoryUpdateRequest;
import com.techstore.productservice.dto.request.ProductRequest;
import com.techstore.productservice.dto.response.ProductResponse;
import com.techstore.productservice.entity.Category;
import com.techstore.productservice.entity.Product;
import com.techstore.productservice.entity.ProductImage;
import com.techstore.productservice.exception.BadRequestException;
import com.techstore.productservice.exception.ConflictException;
import com.techstore.productservice.exception.ResourceNotFoundException;
import com.techstore.productservice.repository.CategoryRepository;
import com.techstore.productservice.repository.ProductRepository;
import com.techstore.productservice.repository.ProductSpecification;
import com.techstore.productservice.service.DtoMapper;
import com.techstore.productservice.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final DtoMapper dtoMapper;

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> getProducts(
            String search,
            String categorySlug,
            String brand,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Boolean inStockOnly,
            Boolean specialOfferOnly,
            String sort
    ) {
        Specification<Product> spec = ProductSpecification.withFilters(
                search, categorySlug, brand, minPrice, maxPrice, inStockOnly, specialOfferOnly, true
        );
        List<Product> products = new ArrayList<>(productRepository.findAll(spec));
        sortProducts(products, sort);
        return products.stream().map(dtoMapper::toProductResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {
        Product product = productRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        return dtoMapper.toProductResponse(product);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse getProductBySlug(String slug) {
        Product product = productRepository.findBySlugAndActiveTrue(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with slug: " + slug));
        return dtoMapper.toProductResponse(product);
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getActiveBrands() {
        return productRepository.findDistinctActiveBrands();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> getAllAdminProducts() {
        return productRepository.findAll().stream()
                .sorted(Comparator.comparing(Product::getCreatedAt).reversed())
                .map(dtoMapper::toProductResponse)
                .toList();
    }

    @Override
    @Transactional
    public ProductResponse createProduct(ProductRequest request) {
        if (productRepository.existsBySkuIgnoreCase(request.sku().trim())) {
            throw new ConflictException("A product with SKU '" + request.sku() + "' already exists.");
        }
        validatePricing(request.price(), request.discountPrice());

        Category category = categoryRepository.findBySlug(request.categorySlug().trim())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + request.categorySlug()));

        String slug = generateUniqueSlug(request.name());

        Product product = Product.builder()
                .sku(request.sku().trim())
                .name(request.name().trim())
                .slug(slug)
                .brand(request.brand().trim())
                .category(category)
                .shortDescription(request.shortDescription().trim())
                .description(request.description().trim())
                .price(request.price())
                .discountPrice(normalizeDiscount(request.price(), request.discountPrice()))
                .stockQuantity(request.stockQuantity())
                .lowStockThreshold(request.lowStockThreshold() != null ? request.lowStockThreshold() : 5)
                .warrantyMonths(request.warrantyMonths() != null ? request.warrantyMonths() : 12)
                .trending(Boolean.TRUE.equals(request.trending()))
                .newArrival(request.newArrival() == null || request.newArrival())
                .specialOffer(Boolean.TRUE.equals(request.specialOffer())
                        || (request.discountPrice() != null && request.discountPrice().compareTo(request.price()) < 0))
                .active(request.active() == null || request.active())
                .specifications(request.specifications() != null
                        ? new LinkedHashMap<>(request.specifications())
                        : new LinkedHashMap<>())
                .build();

        attachImages(product, request.imageUrl(), request.galleryImages());
        return dtoMapper.toProductResponse(productRepository.save(product));
    }

    @Override
    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));

        String newSku = request.sku().trim();
        if (!product.getSku().equalsIgnoreCase(newSku) && productRepository.existsBySkuIgnoreCase(newSku)) {
            throw new ConflictException("A product with SKU '" + newSku + "' already exists.");
        }
        validatePricing(request.price(), request.discountPrice());

        Category category = categoryRepository.findBySlug(request.categorySlug().trim())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + request.categorySlug()));

        product.setSku(newSku);
        product.setName(request.name().trim());
        product.setBrand(request.brand().trim());
        product.setCategory(category);
        product.setShortDescription(request.shortDescription().trim());
        product.setDescription(request.description().trim());
        product.setPrice(request.price());
        product.setDiscountPrice(normalizeDiscount(request.price(), request.discountPrice()));
        product.setStockQuantity(request.stockQuantity());
        if (request.lowStockThreshold() != null) product.setLowStockThreshold(request.lowStockThreshold());
        if (request.warrantyMonths() != null) product.setWarrantyMonths(request.warrantyMonths());
        if (request.trending() != null) product.setTrending(request.trending());
        if (request.newArrival() != null) product.setNewArrival(request.newArrival());
        if (request.specialOffer() != null) product.setSpecialOffer(request.specialOffer());
        if (request.active() != null) product.setActive(request.active());

        if (request.specifications() != null) {
            product.getSpecifications().clear();
            product.getSpecifications().putAll(request.specifications());
        }

        product.getImages().clear();
        attachImages(product, request.imageUrl(), request.galleryImages());

        return dtoMapper.toProductResponse(productRepository.save(product));
    }

    @Override
    @Transactional
    public ProductResponse updateInventory(Long id, InventoryUpdateRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        product.setStockQuantity(request.stockQuantity());
        return dtoMapper.toProductResponse(productRepository.save(product));
    }

    @Override
    @Transactional
    public void deleteProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        product.setActive(false);
        productRepository.save(product);
    }

    private void validatePricing(BigDecimal price, BigDecimal discountPrice) {
        if (discountPrice != null && discountPrice.compareTo(BigDecimal.ZERO) > 0
                && discountPrice.compareTo(price) >= 0) {
            throw new BadRequestException("Discount price must be strictly less than regular price.");
        }
    }

    private BigDecimal normalizeDiscount(BigDecimal price, BigDecimal discountPrice) {
        if (discountPrice == null || discountPrice.compareTo(BigDecimal.ZERO) <= 0
                || discountPrice.compareTo(price) >= 0) {
            return null;
        }
        return discountPrice;
    }

    private void attachImages(Product product, String primaryUrl, List<String> galleryImages) {
        List<String> urls = new ArrayList<>();
        urls.add(primaryUrl.trim());
        if (galleryImages != null) {
            for (String url : galleryImages) {
                if (url != null && !url.isBlank() && !urls.contains(url.trim())) {
                    urls.add(url.trim());
                }
            }
        }
        for (int i = 0; i < urls.size(); i++) {
            product.getImages().add(ProductImage.builder()
                    .product(product)
                    .imageUrl(urls.get(i))
                    .primaryImage(i == 0)
                    .displayOrder(i)
                    .build());
        }
    }

    private String generateUniqueSlug(String name) {
        String base = name.trim().toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)+", "");
        String candidate = base;
        int suffix = 1;
        while (productRepository.existsBySlug(candidate)) {
            candidate = base + "-" + suffix++;
        }
        return candidate;
    }

    private void sortProducts(List<Product> products, String sort) {
        if (sort == null) sort = "featured";
        switch (sort) {
            case "price-asc" -> products.sort(Comparator.comparing(Product::getEffectivePrice));
            case "price-desc" -> products.sort(Comparator.comparing(Product::getEffectivePrice).reversed());
            case "newest" -> products.sort(Comparator.comparing(Product::getCreatedAt).reversed());
            case "discount" -> products.sort(Comparator.comparingInt(this::discountPercent).reversed());
            default -> products.sort(
                    Comparator.comparing(Product::isTrending).reversed()
                            .thenComparing(Comparator.comparingDouble(Product::getRating).reversed())
            );
        }
    }

    private int discountPercent(Product p) {
        if (p.getDiscountPrice() == null || p.getDiscountPrice().compareTo(p.getPrice()) >= 0) {
            return 0;
        }
        BigDecimal diff = p.getPrice().subtract(p.getDiscountPrice());
        return diff.multiply(BigDecimal.valueOf(100))
                .divide(p.getPrice(), 0, RoundingMode.HALF_UP)
                .intValue();
    }
}
