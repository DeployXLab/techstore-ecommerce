package com.techstore.orderservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

/**
 * TechStore order-service: checkout, customer orders, admin order
 * management and the admin dashboard. Extracted from the monolithic
 * backend as Member 4's microservice.
 *
 * Identity comes only from the JWT issued by user-service (subject =
 * email, claims: userId, roles, optionally name/fullName); this
 * service has no users table and never reads the user database, so a
 * customer who exists only in user-service can still check out.
 * Stock is reserved/restored through product-service and the cart is
 * read/cleared through cart-service over their internal APIs.
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class OrderServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderServiceApplication.class, args);
    }
}
