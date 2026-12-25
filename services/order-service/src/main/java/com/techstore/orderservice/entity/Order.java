package com.techstore.orderservice.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * An order owned by this service. The customer is stored as a plain
 * userId plus name/email snapshots taken from the JWT at checkout —
 * there is deliberately no foreign key to a users table, because
 * users live in user-service's database.
 */
@Entity
@Table(name = "orders", indexes = {
    @Index(name = "idx_orders_number", columnList = "orderNumber", unique = true),
    @Index(name = "idx_orders_user_created", columnList = "user_id, createdAt")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String orderNumber;

    /** user-service user id from the JWT userId claim. No FK. */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** Snapshot of the customer's name at checkout. */
    @Column(nullable = false, length = 120)
    private String customerName;

    /** Snapshot of the customer's email (JWT subject) at checkout. */
    @Column(nullable = false, length = 255)
    private String customerEmail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus paymentStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DeliveryType deliveryType;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotal;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal shippingFee;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @Column(nullable = false, length = 120)
    private String shippingName;

    @Column(nullable = false, length = 30)
    private String shippingPhone;

    @Column(nullable = false, length = 255)
    private String shippingAddress;

    @Column(nullable = false, length = 100)
    private String shippingCity;

    @Column(nullable = false, length = 20)
    private String shippingPostalCode;

    @Column(length = 500)
    private String notes;

    @Builder.Default
    // EAGER: items are part of every order response, and checkout/cancel
    // run outside a database transaction (they call other services), so
    // lazy loading would fail on the detached order.
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<OrderItem> items = new ArrayList<>();

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
