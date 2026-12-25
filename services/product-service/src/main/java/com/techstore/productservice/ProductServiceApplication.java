package com.techstore.productservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

/**
 * TechStore product-service: catalogue (categories, products,
 * images, specifications), admin product/inventory management and
 * the internal stock API used by cart-service and order-service.
 * Extracted from the monolithic backend as Member 2's microservice.
 *
 * It does not issue tokens and has no user tables: it verifies the
 * JWT issued by user-service (subject = email, claims: userId,
 * roles) with the shared JWT_SECRET.
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class ProductServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ProductServiceApplication.class, args);
    }
}
