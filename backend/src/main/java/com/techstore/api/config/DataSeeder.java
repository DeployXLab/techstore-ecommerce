package com.techstore.api.config;

import com.techstore.api.entity.*;
import com.techstore.api.repository.CategoryRepository;
import com.techstore.api.repository.ProductRepository;
import com.techstore.api.repository.RoleRepository;
import com.techstore.api.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        Role customerRole = ensureRole(RoleName.ROLE_CUSTOMER);
        Role adminRole = ensureRole(RoleName.ROLE_ADMIN);

        ensureUser("Kasun Perera", "customer@techstore.lk", "+94 77 123 4567", "demo1234", Set.of(customerRole));
        ensureUser("TechStore Admin", "admin@techstore.lk", "+94 11 234 5678", "demo1234", Set.of(adminRole, customerRole));

        if (categoryRepository.count() == 0) {
            seedCategoriesAndProducts();
        }
    }

    private Role ensureRole(RoleName roleName) {
        return roleRepository.findByName(roleName)
                .orElseGet(() -> roleRepository.save(Role.builder().name(roleName).build()));
    }

    private void ensureUser(String fullName, String email, String phone, String rawPassword, Set<Role> roles) {
        if (!userRepository.existsByEmailIgnoreCase(email)) {
            User user = User.builder()
                    .fullName(fullName)
                    .email(email)
                    .phone(phone)
                    .passwordHash(passwordEncoder.encode(rawPassword))
                    .roles(roles)
                    .enabled(true)
                    .build();
            userRepository.save(user);
            log.info("Seeded default user: {}", email);
        }
    }

    private void seedCategoriesAndProducts() {
        Category laptops = saveCategory("Laptops", "laptops", "Ultrabooks, business notebooks, and creator workstations.", "Laptop",
                "https://images.unsplash.com/photo-1517336714731-489689fd1ca8?auto=format&fit=crop&w=600&q=80");
        Category desktops = saveCategory("Desktop Computers", "desktop-computers", "High-performance desktops, All-in-One PCs, and mini towers.", "Monitor",
                "https://images.unsplash.com/photo-1587831990711-23ca6441447b?auto=format&fit=crop&w=600&q=80");
        Category mobiles = saveCategory("Mobile Phones", "mobile-phones", "Flagship 5G smartphones and official warranty devices.", "Smartphone",
                "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?auto=format&fit=crop&w=600&q=80");
        Category accessories = saveCategory("Computer Accessories", "computer-accessories", "Mechanical keyboards, precision mice, hubs, and webcams.", "Keyboard",
                "https://images.unsplash.com/photo-1527814050087-3793815479db?auto=format&fit=crop&w=600&q=80");
        Category gaming = saveCategory("Gaming", "gaming", "RTX gaming rigs, 144Hz+ monitors, headsets, and controllers.", "Gamepad2",
                "https://images.unsplash.com/photo-1593305841991-05c297ba4575?auto=format&fit=crop&w=600&q=80");
        Category networking = saveCategory("Networking", "networking", "Wi-Fi 6/6E routers, mesh systems, and gigabit switches.", "Wifi",
                "https://images.unsplash.com/photo-1544197150-b99a580bb7a8?auto=format&fit=crop&w=600&q=80");
        Category storage = saveCategory("Storage Devices", "storage-devices", "NVMe Gen4 SSDs, portable drives, and NAS storage.", "HardDrive",
                "https://images.unsplash.com/photo-1597872200969-2b65d56bd16b?auto=format&fit=crop&w=600&q=80");

        List<Product> products = List.of(
            buildProduct("TS-LAP-001", "Apple MacBook Air 13\" M3 (8GB / 256GB SSD)", "apple-macbook-air-13-m3-256gb", "Apple", laptops,
                "Supercharged by the M3 chip with 18-hour battery life and Liquid Retina display.",
                "Ultra-thin MacBook Air 13-inch powered by Apple M3 with MagSafe 3 charging, two Thunderbolt ports, and fanless aluminum design.",
                369000, 339000, 14, 12, true, true, true,
                "https://images.unsplash.com/photo-1517336714731-489689fd1ca8?auto=format&fit=crop&w=800&q=80",
                Map.of("Processor", "Apple M3 8-Core", "Memory", "8GB Unified", "Storage", "256GB SSD", "Display", "13.6\" Liquid Retina")),
            buildProduct("TS-LAP-002", "ASUS Zenbook 14 OLED (Core Ultra 7 / 16GB / 1TB)", "asus-zenbook-14-oled-ultra-7", "ASUS", laptops,
                "Sleek 1.2kg ultrabook with 3K 120Hz Lumina OLED display and Intel Core Ultra 7.",
                "Engineered for professionals and university students featuring Intel AI Boost NPU, 16GB LPDDR5X RAM, and 1TB PCIe 4.0 SSD.",
                415000, 389000, 9, 24, true, false, true,
                "https://images.unsplash.com/photo-1593642632823-8f785ba67e45?auto=format&fit=crop&w=800&q=80",
                Map.of("Processor", "Intel Core Ultra 7 155H", "Memory", "16GB LPDDR5X", "Storage", "1TB NVMe SSD")),
            buildProduct("TS-DSK-001", "TechStore ProWork Creator PC (i7-14700 / 32GB / 1TB)", "techstore-prowork-creator-pc-i7", "Dell", desktops,
                "Compact workstation desktop built for 4K editing, Docker workloads, and compiling.",
                "High-airflow workstation with Intel Core i7-14700, 32GB DDR5 memory, 1TB Gen4 NVMe SSD, and 650W 80+ Gold PSU.",
                445000, 419000, 6, 36, true, false, true,
                "https://images.unsplash.com/photo-1587831990711-23ca6441447b?auto=format&fit=crop&w=800&q=80",
                Map.of("Processor", "Intel Core i7-14700", "Memory", "32GB DDR5", "Storage", "1TB Gen4 NVMe")),
            buildProduct("TS-MOB-001", "Apple iPhone 16 Pro 256GB (Desert Titanium - TRCSL)", "apple-iphone-16-pro-256gb", "Apple", mobiles,
                "A18 Pro chip, 4K 120fps Dolby Vision video, Camera Control & Grade 5 Titanium.",
                "Official TRCSL-approved iPhone 16 Pro with 6.3-inch Super Retina XDR ProMotion display and 5x Telephoto lens.",
                429000, 399000, 12, 12, true, true, true,
                "https://images.unsplash.com/photo-1695048133142-1a20484d2569?auto=format&fit=crop&w=800&q=80",
                Map.of("Chipset", "Apple A18 Pro", "Storage", "256GB", "Display", "6.3\" ProMotion 120Hz")),
            buildProduct("TS-MOB-002", "Samsung Galaxy S24 Ultra 5G (12GB / 256GB)", "samsung-galaxy-s24-ultra-256gb", "Samsung", mobiles,
                "Titanium frame, built-in S Pen, Galaxy AI features, and 200MP Quad Telephoto camera.",
                "Flagship productivity smartphone powered by Snapdragon 8 Gen 3 with Gorilla Armor display and 5000mAh battery.",
                345000, 315000, 8, 12, true, false, true,
                "https://images.unsplash.com/photo-1610945415295-d9bbf067e59c?auto=format&fit=crop&w=800&q=80",
                Map.of("Processor", "Snapdragon 8 Gen 3", "Memory", "12GB / 256GB", "Battery", "5000mAh")),
            buildProduct("TS-ACC-001", "Logitech MX Master 3S Wireless Performance Mouse", "logitech-mx-master-3s-mouse", "Logitech", accessories,
                "8000 DPI Darkfield sensor, quiet clicks, MagSpeed electromagnetic scroll wheel.",
                "Gold-standard productivity mouse tracking on glass with multi-device Bluetooth and Logi Bolt receiver.",
                38500, 34900, 25, 12, true, false, true,
                "https://images.unsplash.com/photo-1527814050087-3793815479db?auto=format&fit=crop&w=800&q=80",
                Map.of("Sensor", "8000 DPI Darkfield", "Connectivity", "Bluetooth + Logi Bolt")),
            buildProduct("TS-GAM-001", "ASUS ROG Strix G16 Gaming Laptop (i7-13650HX / RTX 4060)", "asus-rog-strix-g16-rtx4060", "ASUS", gaming,
                "165Hz ROG Nebula display, RTX 4060 8GB GPU, Tri-Fan cooling with liquid metal.",
                "High-FPS gaming and 3D workstation featuring MUX Switch, 16GB DDR5 memory, and 1TB PCIe 4.0 SSD.",
                549000, 499000, 5, 24, true, true, true,
                "https://images.unsplash.com/photo-1603302576837-37561b2e2302?auto=format&fit=crop&w=800&q=80",
                Map.of("Processor", "Intel Core i7-13650HX", "Graphics", "RTX 4060 8GB", "Display", "16\" 165Hz")),
            buildProduct("TS-NET-001", "TP-Link Archer AX55 AX3000 Dual-Band Wi-Fi 6 Router", "tp-link-archer-ax55-wifi6-router", "TP-Link", networking,
                "Up to 3 Gbps Wi-Fi 6 speeds, OFDMA, 4 high-gain antennas & HomeShield security.",
                "Ideal for SLT Fibre and Dialog broadband connections with 4 Gigabit LAN ports and OneMesh support.",
                26500, 22900, 19, 24, true, false, true,
                "https://images.unsplash.com/photo-1544197150-b99a580bb7a8?auto=format&fit=crop&w=800&q=80",
                Map.of("Standard", "Wi-Fi 6 AX3000", "Ports", "1x WAN + 4x Gigabit LAN")),
            buildProduct("TS-STR-001", "Samsung 990 PRO 2TB PCIe 4.0 NVMe M.2 SSD", "samsung-990-pro-2tb-nvme-ssd", "Samsung", storage,
                "Blistering 7,450 MB/s sequential read speed for gaming PCs, PS5 & workstations.",
                "Flagship PCIe Gen4 x4 NVMe SSD with nickel-coated thermal controller and Samsung V-NAND.",
                68500, 61900, 16, 60, true, true, true,
                "https://images.unsplash.com/photo-1597872200969-2b65d56bd16b?auto=format&fit=crop&w=800&q=80",
                Map.of("Capacity", "2TB", "Interface", "PCIe Gen 4.0 x4 NVMe", "ReadSpeed", "7,450 MB/s")),
            buildProduct("TS-LAP-003", "Lenovo ThinkPad E16 Gen 2 (Ryzen 7 / 16GB / 512GB)", "lenovo-thinkpad-e16-gen2", "Lenovo", laptops,
                "Enterprise reliability with legendary ThinkPad keyboard and 16-inch anti-glare screen.",
                "Built for software engineers and corporate teams, featuring MIL-STD-810H durability and RJ-45 Gigabit Ethernet.",
                298000, 0, 11, 24, false, true, false,
                "https://images.unsplash.com/photo-1525547719571-a2d4ac8945e2?auto=format&fit=crop&w=800&q=80",
                Map.of("Processor", "AMD Ryzen 7 7735U", "Memory", "16GB DDR5", "Storage", "512GB NVMe SSD")),
            buildProduct("TS-DSK-002", "Apple iMac 24\" M3 All-in-One (8GB / 256GB / Blue)", "apple-imac-24-m3-blue", "Apple", desktops,
                "4.5K Retina display all-in-one desktop with color-matched Magic Keyboard & Mouse.",
                "Strikingly thin 11.5mm iMac 24-inch with 4.5K Retina display, studio mics, and Spatial Audio.",
                485000, 0, 3, 12, false, true, false,
                "https://images.unsplash.com/photo-1527443224154-c4a3942d3acf?auto=format&fit=crop&w=800&q=80",
                Map.of("Processor", "Apple M3", "Display", "24\" 4.5K Retina", "Storage", "256GB SSD")),
            buildProduct("TS-ACC-002", "Keychron K2 Pro QMK/VIA Wireless Mechanical Keyboard", "keychron-k2-pro-mechanical-keyboard", "Keychron", accessories,
                "75% compact hot-swappable aluminum mechanical keyboard with PBT keycaps.",
                "Customizable wireless mechanical keyboard supporting QMK/VIA remapping and seamless Mac/Windows toggle.",
                36000, 0, 15, 12, false, true, false,
                "https://images.unsplash.com/photo-1587829741301-dc798b83add3?auto=format&fit=crop&w=800&q=80",
                Map.of("Layout", "75% (84 Keys)", "Connectivity", "Bluetooth 5.1 & USB-C")),
            buildProduct("TS-GAM-002", "LG UltraGear 27\" QHD 180Hz IPS Gaming Monitor", "lg-ultragear-27-qhd-180hz", "LG", gaming,
                "1ms GtG response time, 2560x1440 Nano IPS, G-SYNC Compatible & HDR10.",
                "Crisp 1440p clarity paired with 180Hz refresh rate and ergonomic height/tilt/pivot stand.",
                128000, 114000, 10, 36, true, false, true,
                "https://images.unsplash.com/photo-1527443154391-507e9dc6c5cc?auto=format&fit=crop&w=800&q=80",
                Map.of("Panel", "27\" QHD IPS", "RefreshRate", "180Hz", "ResponseTime", "1ms GtG")),
            buildProduct("TS-NET-002", "TP-Link Deco X50 AX3000 Whole-Home Mesh Wi-Fi (2-Pack)", "tp-link-deco-x50-mesh-2pack", "TP-Link", networking,
                "Seamless multi-floor roaming coverage up to 4,500 sq.ft with AI-Driven Mesh.",
                "Two sleek Deco nodes working under a single SSID with 3 Gigabit ports per unit.",
                54000, 0, 4, 24, false, true, false,
                "https://images.unsplash.com/photo-1558494949-ef010cbdcc31?auto=format&fit=crop&w=800&q=80",
                Map.of("Coverage", "Up to 4,500 sq.ft", "Ports", "3x Gigabit per Node")),
            buildProduct("TS-STR-002", "Kingston XS1000 1TB External USB 3.2 Gen 2 Portable SSD", "kingston-xs1000-1tb-portable-ssd", "Kingston", storage,
                "Pocket-sized 29g portable SSD with 1,050 MB/s read speed & USB-C cable.",
                "Ultra-compact backup drive for students, photographers, and iPhone ProRes recording.",
                29900, 26500, 28, 36, false, true, true,
                "https://images.unsplash.com/photo-1531492746076-161ca9bcad58?auto=format&fit=crop&w=800&q=80",
                Map.of("Capacity", "1TB", "Speed", "1,050 MB/s Read", "Weight", "28.7g"))
        );

        productRepository.saveAll(products);
        log.info("Seeded {} categories and {} sample products.", categoryRepository.count(), products.size());
    }

    private Category saveCategory(String name, String slug, String desc, String icon, String imageUrl) {
        return categoryRepository.save(Category.builder()
                .name(name)
                .slug(slug)
                .description(desc)
                .iconName(icon)
                .imageUrl(imageUrl)
                .active(true)
                .build());
    }

    private Product buildProduct(
            String sku,
            String name,
            String slug,
            String brand,
            Category category,
            String shortDesc,
            String desc,
            double price,
            double discountPrice,
            int stock,
            int warrantyMonths,
            boolean trending,
            boolean newArrival,
            boolean specialOffer,
            String imageUrl,
            Map<String, String> specs
    ) {
        Product product = Product.builder()
                .sku(sku)
                .name(name)
                .slug(slug)
                .brand(brand)
                .category(category)
                .shortDescription(shortDesc)
                .description(desc)
                .price(BigDecimal.valueOf(price))
                .discountPrice(discountPrice > 0 ? BigDecimal.valueOf(discountPrice) : null)
                .stockQuantity(stock)
                .lowStockThreshold(5)
                .warrantyMonths(warrantyMonths)
                .trending(trending)
                .newArrival(newArrival)
                .specialOffer(specialOffer)
                .active(true)
                .rating(4.8)
                .reviewCount(20)
                .specifications(specs)
                .build();

        product.getImages().add(ProductImage.builder()
                .product(product)
                .imageUrl(imageUrl)
                .primaryImage(true)
                .displayOrder(0)
                .build());

        return product;
    }
}
