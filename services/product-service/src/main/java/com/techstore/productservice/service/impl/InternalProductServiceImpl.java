package com.techstore.productservice.service.impl;

import com.techstore.productservice.dto.internal.ProductBatchRequest;
import com.techstore.productservice.dto.internal.ProductStatsResponse;
import com.techstore.productservice.dto.internal.ReserveStockResponse;
import com.techstore.productservice.dto.internal.StockItemsRequest;
import com.techstore.productservice.dto.response.ProductResponse;
import com.techstore.productservice.entity.Product;
import com.techstore.productservice.entity.ProductImage;
import com.techstore.productservice.exception.InsufficientStockException;
import com.techstore.productservice.exception.ResourceNotFoundException;
import com.techstore.productservice.repository.ProductRepository;
import com.techstore.productservice.service.DtoMapper;
import com.techstore.productservice.service.InternalProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class InternalProductServiceImpl implements InternalProductService {

    private final ProductRepository productRepository;
    private final DtoMapper dtoMapper;

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> getProductsBatch(ProductBatchRequest request) {
        // Preserve the requested order (including any repeated ids);
        // omit ids that do not exist. Inactive products are
        // included so callers can see active=false.
        List<ProductResponse> result = new ArrayList<>();
        for (Long productId : request.productIds()) {
            productRepository.findById(productId)
                    .map(dtoMapper::toProductResponse)
                    .ifPresent(result::add);
        }
        return result;
    }

    @Override
    @Transactional
    public ReserveStockResponse reserveStock(StockItemsRequest request) {
        Map<Long, Integer> quantities = aggregate(request);

        // Lock rows in id order so concurrent reservations cannot
        // deadlock each other, whatever order items arrived in.
        // (Same pessimistic lock the monolith used at checkout.)
        Map<Long, Product> locked = lockProducts(quantities);

        // Validate everything before changing any stock:
        // the reservation is all-or-nothing. Any exception also
        // rolls the transaction back.
        for (Map.Entry<Long, Integer> entry : quantities.entrySet()) {
            Product product = locked.get(entry.getKey());
            if (product == null || !product.isActive()) {
                throw new ResourceNotFoundException("Product not found with id: " + entry.getKey());
            }
            if (product.getStockQuantity() < entry.getValue()) {
                throw new InsufficientStockException(
                        "Insufficient stock for '" + product.getName() + "'. Available: " + product.getStockQuantity()
                );
            }
        }

        List<ReserveStockResponse.Item> items = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : quantities.entrySet()) {
            Product product = locked.get(entry.getKey());
            int quantity = entry.getValue();
            product.setStockQuantity(product.getStockQuantity() - quantity);
            productRepository.save(product);

            BigDecimal unitPrice = effectivePrice(product);
            items.add(new ReserveStockResponse.Item(
                    product.getId(),
                    product.getSlug(),
                    product.getName(),
                    product.getSku(),
                    primaryImageUrl(product),
                    unitPrice,
                    quantity,
                    unitPrice.multiply(BigDecimal.valueOf(quantity))
            ));
        }
        return new ReserveStockResponse(items);
    }

    @Override
    @Transactional
    public void restoreStock(StockItemsRequest request) {
        Map<Long, Integer> quantities = aggregate(request);
        Map<Long, Product> locked = lockProducts(quantities);
        for (Map.Entry<Long, Integer> entry : quantities.entrySet()) {
            Product product = locked.get(entry.getKey());
            // Missing products are ignored (monolith restoreStock
            // did the same); inactive products still get stock back.
            if (product != null) {
                product.setStockQuantity(product.getStockQuantity() + entry.getValue());
                productRepository.save(product);
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public ProductStatsResponse getStats() {
        // Definitions copied from the monolith dashboard
        // (OrderServiceImpl.getAdminDashboard).
        List<Product> allProducts = productRepository.findAll();

        long lowStockCount = allProducts.stream()
                .filter(p -> p.getStockQuantity() > 0 && p.getStockQuantity() <= p.getLowStockThreshold())
                .count();

        long outOfStockCount = allProducts.stream()
                .filter(p -> p.getStockQuantity() == 0)
                .count();

        List<ProductResponse> lowStockProducts = allProducts.stream()
                .filter(p -> p.getStockQuantity() <= p.getLowStockThreshold())
                .sorted(Comparator.comparingInt(Product::getStockQuantity))
                .map(dtoMapper::toProductResponse)
                .toList();

        return new ProductStatsResponse(
                allProducts.size(),
                lowStockCount,
                outOfStockCount,
                lowStockProducts
        );
    }

    /** Sums duplicate productIds, keeping first-seen order. */
    private Map<Long, Integer> aggregate(StockItemsRequest request) {
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        for (StockItemsRequest.Item item : request.items()) {
            quantities.merge(item.productId(), item.quantity(), Integer::sum);
        }
        return quantities;
    }

    private Map<Long, Product> lockProducts(Map<Long, Integer> quantities) {
        Map<Long, Product> locked = new LinkedHashMap<>();
        quantities.keySet().stream()
                .sorted()
                .forEach(id -> productRepository.findByIdForUpdate(id)
                        .ifPresent(product -> locked.put(id, product)));
        return locked;
    }

    private BigDecimal effectivePrice(Product product) {
        return product.getDiscountPrice() != null
                ? product.getDiscountPrice()
                : product.getPrice();
    }

    private String primaryImageUrl(Product product) {
        return product.getImages().stream()
                .filter(ProductImage::isPrimaryImage)
                .map(ProductImage::getImageUrl)
                .findFirst()
                .orElse(product.getImages().isEmpty() ? "" : product.getImages().get(0).getImageUrl());
    }
}
