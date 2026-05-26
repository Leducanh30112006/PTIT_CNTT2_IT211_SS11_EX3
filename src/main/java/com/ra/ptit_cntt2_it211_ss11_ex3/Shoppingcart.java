package com.ra.ptit_cntt2_it211_ss11_ex3;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class Shoppingcart {

}
class Product {
    private Long id;
    private String name;
    private double price;
    private int stock;

    public Product(Long id, String name, double price, int stock) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.stock = stock;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public double getPrice() { return price; }
    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }
}

class CartItem {
    private Long productId;
    private int quantity;

    public CartItem(Long productId, int quantity) {
        this.productId = productId;
        this.quantity = quantity;
    }

    public Long getProductId() { return productId; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
}

class ShoppingCart {
    private Long id;
    private Long userId;
    private List<CartItem> items;

    public ShoppingCart(Long userId) {
        this.userId = userId;
        this.items = new ArrayList<>();
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public List<CartItem> getItems() { return items; }
    public void setId(Long id) { this.id = id; }

    public Optional<CartItem> findItemByProductId(Long productId) {
        return items.stream()
                .filter(item -> item.getProductId().equals(productId))
                .findFirst();
    }

    public void addItem(CartItem item) {
        this.items.add(item);
    }

    public void removeItem(CartItem item) {
        this.items.remove(item);
    }
}

// Repositories
interface ProductRepository {
    Product findById(Long id);
    void save(Product product); // Giả định cập nhật stock
}

interface CartRepository {
    Optional<ShoppingCart> findByUserId(Long userId);
    ShoppingCart save(ShoppingCart cart);
}

// Service cần test
class ShoppingCartService {
    private final ProductRepository productRepository;
    private final CartRepository cartRepository;

    public ShoppingCartService(ProductRepository productRepository, CartRepository cartRepository) {
        this.productRepository = productRepository;
        this.cartRepository = cartRepository;
    }

    /**
     * Thêm sản phẩm vào giỏ hàng của người dùng.
     * Nếu sản phẩm đã có trong giỏ, tăng số lượng.
     * Kiểm tra tồn kho sản phẩm.
     *
     * @param userId ID của người dùng.
     * @param productId ID của sản phẩm.
     * @param quantity Số lượng muốn thêm.
     * @return ShoppingCart đã cập nhật.
     * @throws IllegalArgumentException nếu sản phẩm không tồn tại.
     * @throws IllegalStateException nếu không đủ tồn kho.
     */
    public ShoppingCart addProductToCart(Long userId, Long productId, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }

        Product product = productRepository.findById(productId);
        if (product == null) {
            throw new IllegalArgumentException("Product not found");
        }

        ShoppingCart cart = cartRepository.findByUserId(userId)
                .orElseGet(() -> new ShoppingCart(userId));

        Optional<CartItem> existingItem = cart.findItemByProductId(productId);
        int currentQuantityInCart = existingItem.map(CartItem::getQuantity).orElse(0);
        int totalRequestedQuantity = currentQuantityInCart + quantity;

        if (product.getStock() < totalRequestedQuantity) {
            throw new IllegalStateException("Not enough stock for product: " + product.getName());
        }

        if (existingItem.isPresent()) {
            existingItem.get().setQuantity(totalRequestedQuantity);
        } else {
            cart.addItem(new CartItem(productId, quantity));
        }

        return cartRepository.save(cart);
    }

    /**
     * Cập nhật số lượng sản phẩm trong giỏ hàng.
     * @param userId ID của người dùng.
     * @param productId ID của sản phẩm.
     * @param newQuantity Số lượng mới.
     * @return ShoppingCart đã cập nhật.
     * @throws IllegalArgumentException nếu sản phẩm không tồn tại trong giỏ hoặc số lượng mới <= 0.
     * @throws IllegalStateException nếu không đủ tồn kho cho số lượng mới.
     */
    public ShoppingCart updateProductQuantity(Long userId, Long productId, int newQuantity) {
        if (newQuantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }

        ShoppingCart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Cart not found for user: " + userId));

        CartItem itemToUpdate = cart.findItemByProductId(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found in cart: " + productId));

        Product product = productRepository.findById(productId);
        if (product == null) {
            throw new IllegalArgumentException("Product not found in database: " + productId); // Should ideally not happen if product was added
        }

        if (product.getStock() < newQuantity) {
            throw new IllegalStateException("Not enough stock for product: " + product.getName());
        }

        itemToUpdate.setQuantity(newQuantity);
        return cartRepository.save(cart);
    }

    /**
     * Xóa sản phẩm khỏi giỏ hàng.
     * @param userId ID của người dùng.
     * @param productId ID của sản phẩm.
     * @return ShoppingCart đã cập nhật.
     * @throws IllegalArgumentException nếu giỏ hàng không tồn tại hoặc sản phẩm không có trong giỏ.
     */
    public ShoppingCart removeProductFromCart(Long userId, Long productId) {
        ShoppingCart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Cart not found for user: " + userId));

        CartItem itemToRemove = cart.findItemByProductId(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found in cart: " + productId));

        cart.removeItem(itemToRemove);
        return cartRepository.save(cart);
    }
}