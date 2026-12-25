package com.techstore.orderservice.controller;

import com.techstore.orderservice.client.CartClient;
import com.techstore.orderservice.client.InternalItem;
import com.techstore.orderservice.client.ProductClient;
import com.techstore.orderservice.repository.OrderRepository;
import com.techstore.orderservice.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * End-to-end API tests on H2 with downstream clients mocked: a
 * customer who exists only in user-service (no row anywhere in this
 * service) can check out from JWT claims alone, and admin endpoints
 * reject customers.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OrderApiIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;
    @Autowired private OrderRepository orderRepository;

    @MockBean private ProductClient productClient;
    @MockBean private CartClient cartClient;

    private String customerToken;
    private String adminToken;

    @BeforeEach
    void setUp() {
        orderRepository.deleteAll();
        // User 999 has no record in this service (there is no users
        // table); the token is the whole identity, as after a fresh
        // registration in user-service.
        customerToken = jwtService.generateToken(
                999L, "new@techstore.lk", null, List.of("ROLE_CUSTOMER"));
        adminToken = jwtService.generateToken(
                1L, "admin@techstore.lk", null, List.of("ROLE_ADMIN"));
    }

    private void stubReserve() {
        when(productClient.reserve(anyList())).thenReturn(List.of(
                new ProductClient.ReservedItem(
                        11L, "logitech-mouse", "Logitech Mouse", "SKU-11",
                        "https://img/11.png", BigDecimal.valueOf(20000), 1,
                        BigDecimal.valueOf(20000))));
    }

    private String checkoutJson() {
        return """
                {
                  "shippingName": "Kasun Perera",
                  "shippingPhone": "+94771234567",
                  "shippingAddress": "42 Galle Rd",
                  "shippingCity": "Colombo",
                  "shippingPostalCode": "00300",
                  "deliveryType": "DELIVERY",
                  "paymentMethod": "COD",
                  "items": [{"productId": 11, "quantity": 1}]
                }
                """;
    }

    @Test
    void newlyRegisteredUser_canCheckoutFromJwtClaimsOnly() throws Exception {
        stubReserve();

        mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(checkoutJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(999))
                .andExpect(jsonPath("$.customerEmail").value("new@techstore.lk"))
                .andExpect(jsonPath("$.customerName").value("Kasun Perera"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.paymentStatus").value("PENDING"))
                .andExpect(jsonPath("$.subtotal").value(isOneOf(20000, 20000.0)))
                .andExpect(jsonPath("$.shippingFee").value(isOneOf(750, 750.0)))
                .andExpect(jsonPath("$.totalAmount").value(isOneOf(20750, 20750.0)))
                .andExpect(jsonPath("$.items[0].productId").value(11))
                .andExpect(jsonPath("$.items[0].productName").value("Logitech Mouse"));

        verify(productClient).reserve(List.of(new InternalItem(11L, 1)));
        verify(cartClient).clearItems(999L);
    }

    @Test
    void checkout_requiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(checkoutJson()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
        verify(productClient, never()).reserve(anyList());
    }

    @Test
    void adminEndpoints_forbidCustomers_allowAdmin() throws Exception {
        when(productClient.getStats()).thenReturn(
                new ProductClient.ProductStats(42L, 3L, 1L, List.of()));

        mockMvc.perform(get("/api/v1/admin/dashboard")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/v1/admin/orders")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/admin/dashboard")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalProducts").value(42))
                .andExpect(jsonPath("$.lowStockCount").value(3))
                .andExpect(jsonPath("$.outOfStockCount").value(1))
                .andExpect(jsonPath("$.totalOrders").value(0))
                .andExpect(jsonPath("$.recentOrders").isArray())
                .andExpect(jsonPath("$.lowStockProducts").isArray());
    }

    @Test
    void health_isPublicAndNamesTheService() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.service").value("techstore-order-service"))
                .andExpect(jsonPath("$.database").value("UP"));
    }

    @Test
    void cancel_ownPendingOrder_restoresStock() throws Exception {
        stubReserve();
        String body = mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(checkoutJson()))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String orderNumber = body.replaceAll(".*\"orderNumber\":\"([^\"]+)\".*", "$1");

        mockMvc.perform(patch("/api/v1/orders/{orderNumber}/cancel", orderNumber)
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        verify(productClient).restore(List.of(new InternalItem(11L, 1)));
    }
}
