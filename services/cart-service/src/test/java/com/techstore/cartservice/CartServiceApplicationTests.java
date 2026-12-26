package com.techstore.cartservice;

import com.techstore.cartservice.client.ProductClient;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CartServiceApplicationTests {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private ProductClient productClient;

    private String jwt(long userId) throws Exception {
        String secret = "test-only-jwt-secret-change-me-0123456789abcdef";
        var claims = new JWTClaimsSet.Builder()
                .subject("kasun@techstore.lk")
                .claim("userId", userId)
                .claim("roles", List.of("ROLE_CUSTOMER"))
                .issueTime(new Date())
                .expirationTime(new Date(System.currentTimeMillis() + 3600_000))
                .build();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        jwt.sign(new MACSigner(secret.getBytes(StandardCharsets.UTF_8)));
        return jwt.serialize();
    }

    @Test
    void healthEndpoint_returnsUp() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.service").value("techstore-cart-service"))
                .andExpect(jsonPath("$.database").value("UP"));
    }

    @Test
    void cartEndpoint_requiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/cart"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
        mockMvc.perform(get("/api/v1/cart").header("Authorization", "Bearer not-a-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void cartEndpoint_withValidJwtReturnsEmptyCart() throws Exception {
        when(productClient.getProducts(anyCollection())).thenReturn(List.of());
        mockMvc.perform(get("/api/v1/cart").header("Authorization", "Bearer " + jwt(7L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(0))
                .andExpect(jsonPath("$.items").isEmpty());
    }

    @Test
    void internalEndpoints_requireServiceKey() throws Exception {
        mockMvc.perform(get("/internal/v1/carts/7/items"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid or missing internal service key."));
        mockMvc.perform(get("/internal/v1/carts/7/items")
                        .header("X-Internal-Service-Key", "wrong-key"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void internalEndpoints_withKeyGetAndClear() throws Exception {
        mockMvc.perform(get("/internal/v1/carts/999/items")
                        .header("X-Internal-Service-Key", "test-internal-key"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(999))
                .andExpect(jsonPath("$.items").isEmpty());
        // Clearing a non-existent cart is still 204.
        mockMvc.perform(delete("/internal/v1/carts/999/items")
                        .header("X-Internal-Service-Key", "test-internal-key"))
                .andExpect(status().isNoContent());
    }
}
