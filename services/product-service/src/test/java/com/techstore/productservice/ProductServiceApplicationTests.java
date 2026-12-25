package com.techstore.productservice;

import com.techstore.productservice.config.DataSeeder;
import com.techstore.productservice.entity.Category;
import com.techstore.productservice.entity.Product;
import com.techstore.productservice.entity.ProductImage;
import com.techstore.productservice.repository.CategoryRepository;
import com.techstore.productservice.repository.ProductRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductServiceApplicationTests {

    private static final String INTERNAL_KEY = "test-internal-service-key";

    @Autowired private MockMvc mockMvc;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private ProductRepository productRepository;

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    private Category laptops;

    @BeforeEach
    void setUp() {
        productRepository.deleteAll();
        categoryRepository.deleteAll();
        laptops = categoryRepository.save(Category.builder()
                .name("Laptops").slug("laptops").description("desc")
                .iconName("Laptop").imageUrl("https://example.com/cat.jpg")
                .active(true).build());
    }

    // ---------- helpers ----------

    private Product saveProduct(String sku, String name, String brand,
                                String price, String discountPrice,
                                int stock, boolean active) {
        Product product = Product.builder()
                .sku(sku).name(name)
                .slug(name.toLowerCase().replaceAll("[^a-z0-9]+", "-"))
                .brand(brand).category(laptops)
                .shortDescription("short").description("long description")
                .price(new BigDecimal(price))
                .discountPrice(discountPrice != null ? new BigDecimal(discountPrice) : null)
                .stockQuantity(stock).lowStockThreshold(5).warrantyMonths(12)
                .trending(false).newArrival(true)
                .specialOffer(discountPrice != null).active(active)
                .rating(4.8).reviewCount(20)
                .specifications(Map.of("Memory", "16GB"))
                .build();
        product.getImages().add(ProductImage.builder()
                .product(product).imageUrl("https://example.com/" + sku + ".jpg")
                .primaryImage(true).displayOrder(0).build());
        return productRepository.save(product);
    }

    /** Mints a token exactly as user-service does (subject=email, userId+roles claims). */
    private String token(String... roles) {
        Date now = new Date();
        return Jwts.builder()
                .subject("admin@techstore.lk")
                .claim("userId", 2L)
                .claim("roles", List.of(roles))
                .issuedAt(now)
                .expiration(new Date(now.getTime() + 3_600_000))
                .signWith(Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }

    private int stockOf(Long productId) {
        return productRepository.findById(productId).orElseThrow().getStockQuantity();
    }

    // ---------- public catalogue ----------

    @Test
    void healthEndpoint_returnsUp() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.service").value("techstore-product-service"))
                .andExpect(jsonPath("$.database").value("UP"));
    }

    @Test
    void publicProductList_returnsOnlyActive_andSupportsFilters() throws Exception {
        saveProduct("TS-1", "Alpha Laptop", "Apple", "1000.00", "900.00", 10, true);
        saveProduct("TS-2", "Beta Laptop", "ASUS", "500.00", null, 0, true);
        saveProduct("TS-3", "Hidden Laptop", "Apple", "700.00", null, 5, false);

        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/api/v1/products").param("brand", "Apple"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].sku").value("TS-1"))
                .andExpect(jsonPath("$[0].categorySlug").value("laptops"))
                .andExpect(jsonPath("$[0].imageUrl").value("https://example.com/TS-1.jpg"));

        mockMvc.perform(get("/api/v1/products").param("inStockOnly", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/v1/products/brands"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/api/v1/products/slug/alpha-laptop"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sku").value("TS-1"));

        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].slug").value("laptops"))
                .andExpect(jsonPath("$[0].productCount").value(2));
    }

    // ---------- admin security ----------

    @Test
    void adminEndpoints_requireAdminRole() throws Exception {
        saveProduct("TS-1", "Alpha Laptop", "Apple", "1000.00", null, 10, true);

        // No token -> 401, customer token -> 403, admin token -> 200
        mockMvc.perform(get("/api/v1/admin/products"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/api/v1/admin/products")
                        .header("Authorization", "Bearer " + token("ROLE_CUSTOMER")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/v1/admin/products")
                        .header("Authorization", "Bearer " + token("ROLE_ADMIN", "ROLE_CUSTOMER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void adminCanCreateProductAndUpdateInventory() throws Exception {
        String admin = "Bearer " + token("ROLE_ADMIN");

        mockMvc.perform(post("/api/v1/admin/products")
                        .header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"TS-NEW","name":"New Laptop","brand":"Dell",
                                 "categorySlug":"laptops","shortDescription":"short",
                                 "description":"long","price":2000.00,"discountPrice":1800.00,
                                 "stockQuantity":7,"imageUrl":"https://example.com/new.jpg"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sku").value("TS-NEW"))
                .andExpect(jsonPath("$.slug").value("new-laptop"));

        Long id = productRepository.findAll().get(0).getId();
        mockMvc.perform(patch("/api/v1/admin/inventory/" + id)
                        .header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stockQuantity\":42}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stockQuantity").value(42));
    }

    // ---------- internal API ----------

    @Test
    void internalEndpoints_requireServiceKey() throws Exception {
        mockMvc.perform(post("/internal/v1/products/batch")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productIds\":[1]}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/internal/v1/products/batch")
                        .header("X-Internal-Service-Key", "wrong-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productIds\":[1]}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void batch_preservesOrder_includesInactive_omitsMissing() throws Exception {
        Product a = saveProduct("TS-1", "Alpha Laptop", "Apple", "1000.00", null, 10, true);
        Product b = saveProduct("TS-2", "Beta Laptop", "ASUS", "500.00", null, 5, false);

        mockMvc.perform(post("/internal/v1/products/batch")
                        .header("X-Internal-Service-Key", INTERNAL_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productIds\":[" + b.getId() + ",999999," + a.getId() + "]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(b.getId()))
                .andExpect(jsonPath("$[0].active").value(false))
                .andExpect(jsonPath("$[1].id").value(a.getId()))
                .andExpect(jsonPath("$[1].active").value(true));
    }

    @Test
    void reserve_decrementsStock_aggregatesDuplicates_usesDiscountPrice() throws Exception {
        Product a = saveProduct("TS-1", "Alpha Laptop", "Apple", "1000.00", "900.00", 10, true);

        mockMvc.perform(post("/internal/v1/products/reserve")
                        .header("X-Internal-Service-Key", INTERNAL_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":" + a.getId() + ",\"quantity\":2},"
                                + "{\"productId\":" + a.getId() + ",\"quantity\":3}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].productId").value(a.getId()))
                .andExpect(jsonPath("$.items[0].sku").value("TS-1"))
                .andExpect(jsonPath("$.items[0].quantity").value(5))
                .andExpect(jsonPath("$.items[0].unitPrice").value(900.00))
                .andExpect(jsonPath("$.items[0].lineTotal").value(4500.00));

        assertEquals(5, stockOf(a.getId()));
    }

    @Test
    void reserve_isAtomic_whenAnyItemFails() throws Exception {
        Product a = saveProduct("TS-1", "Alpha Laptop", "Apple", "1000.00", null, 10, true);
        Product b = saveProduct("TS-2", "Beta Laptop", "ASUS", "500.00", null, 1, true);

        // Insufficient stock on b -> 422 and a must not be decremented
        mockMvc.perform(post("/internal/v1/products/reserve")
                        .header("X-Internal-Service-Key", INTERNAL_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":" + a.getId() + ",\"quantity\":2},"
                                + "{\"productId\":" + b.getId() + ",\"quantity\":5}]}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(
                        "Insufficient stock for 'Beta Laptop'. Available: 1"));
        assertEquals(10, stockOf(a.getId()));
        assertEquals(1, stockOf(b.getId()));

        // Missing product -> 404, still nothing decremented
        mockMvc.perform(post("/internal/v1/products/reserve")
                        .header("X-Internal-Service-Key", INTERNAL_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":" + a.getId() + ",\"quantity\":2},"
                                + "{\"productId\":999999,\"quantity\":1}]}"))
                .andExpect(status().isNotFound());
        assertEquals(10, stockOf(a.getId()));

        // Inactive product -> 404
        Product inactive = saveProduct("TS-3", "Hidden Laptop", "Apple", "700.00", null, 5, false);
        mockMvc.perform(post("/internal/v1/products/reserve")
                        .header("X-Internal-Service-Key", INTERNAL_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":" + inactive.getId() + ",\"quantity\":1}]}"))
                .andExpect(status().isNotFound());
        assertEquals(5, stockOf(inactive.getId()));
    }

    @Test
    void restore_incrementsStock_andIgnoresMissingProducts() throws Exception {
        Product a = saveProduct("TS-1", "Alpha Laptop", "Apple", "1000.00", null, 3, true);

        mockMvc.perform(post("/internal/v1/products/restore")
                        .header("X-Internal-Service-Key", INTERNAL_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":" + a.getId() + ",\"quantity\":2},"
                                + "{\"productId\":999999,\"quantity\":4}]}"))
                .andExpect(status().isNoContent());

        assertEquals(5, stockOf(a.getId()));
    }

    @Test
    void stats_matchesMonolithDashboardDefinitions() throws Exception {
        saveProduct("TS-1", "Out Laptop", "Apple", "1000.00", null, 0, true);
        saveProduct("TS-2", "Low Laptop", "ASUS", "500.00", null, 3, true);
        saveProduct("TS-3", "Plenty Laptop", "Dell", "600.00", null, 10, true);
        saveProduct("TS-4", "Inactive Low", "Dell", "600.00", null, 2, false);

        mockMvc.perform(get("/internal/v1/products/stats")
                        .header("X-Internal-Service-Key", INTERNAL_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalProducts").value(4))
                .andExpect(jsonPath("$.lowStockCount").value(2))
                .andExpect(jsonPath("$.outOfStockCount").value(1))
                .andExpect(jsonPath("$.lowStockProducts.length()").value(3))
                .andExpect(jsonPath("$.lowStockProducts[0].stockQuantity").value(0))
                .andExpect(jsonPath("$.lowStockProducts[1].stockQuantity").value(2))
                .andExpect(jsonPath("$.lowStockProducts[2].stockQuantity").value(3));
    }

    // ---------- seeding ----------

    @Test
    void seeder_isIdempotent_andSeedsMonolithCatalogue() {
        productRepository.deleteAll();
        categoryRepository.deleteAll();

        DataSeeder seeder = new DataSeeder(categoryRepository, productRepository);
        seeder.run();
        seeder.run();

        assertEquals(7, categoryRepository.count());
        assertEquals(15, productRepository.count());
    }
}
