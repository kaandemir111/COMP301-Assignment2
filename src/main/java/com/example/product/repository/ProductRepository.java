package com.example.product.repository;

import com.example.product.Product;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * In-memory product repository.
 * Holds eight sample products across Electronics, Books, Home and Accessories,
 * including both available and unavailable products.
 */
public class ProductRepository {

    /** Products keyed by ID; LinkedHashMap keeps insertion order for stable output. */
    private final Map<Integer, Product> products = new LinkedHashMap<>();

    public ProductRepository() {
        add(1, "Wireless Mouse", "Ergonomic 2.4 GHz wireless mouse", 449.90, true, "Electronics", 4.4f);
        add(2, "Mechanical Keyboard", "Tenkeyless keyboard with brown switches", 1899.00, true, "Electronics", 4.7f);
        add(3, "Clean Architecture", "Robert C. Martin – software design book", 620.50, true, "Books", 4.6f);
        add(4, "Noise-Cancelling Headphones", "Over-ear Bluetooth headphones", 3499.00, false, "Electronics", 4.5f);
        add(5, "Design Patterns", "Gang of Four – elements of reusable OO software", 780.00, false, "Books", 4.3f);
        add(6, "Ceramic Coffee Mug", "350 ml dishwasher-safe mug", 159.90, true, "Home", 4.1f);
        add(7, "Desk Lamp", "LED desk lamp with adjustable brightness", 899.00, false, "Home", 3.9f);
        add(8, "Leather Wallet", "Slim bifold wallet with RFID protection", 549.00, true, "Accessories", 4.2f);
    }

    private void add(int id, String name, String description, double price,
                     boolean available, String category, float rating) {
        Product product = Product.newBuilder()
                .setProductId(id)
                .setName(name)
                .setDescription(description)
                .setPrice(price)
                .setAvailable(available)
                .setCategory(category)
                .setRating(rating)
                .build();
        products.put(id, product);
    }

    public Optional<Product> findById(int productId) {
        return Optional.ofNullable(products.get(productId));
    }

    public List<Product> findAll() {
        return Collections.unmodifiableList(List.copyOf(products.values()));
    }

    public List<Product> findAvailable() {
        return products.values().stream()
                .filter(Product::getAvailable)
                .toList();
    }
}
