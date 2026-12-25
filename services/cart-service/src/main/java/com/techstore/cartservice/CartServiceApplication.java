package com.techstore.cartservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

/**
 * TechStore cart-service: one cart per user, keyed by the userId JWT claim.
 * Stores only productId + quantity; product details/prices/stock are read
 * live from product-service. No user or product tables here.
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class CartServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(CartServiceApplication.class, args);
    }
}
