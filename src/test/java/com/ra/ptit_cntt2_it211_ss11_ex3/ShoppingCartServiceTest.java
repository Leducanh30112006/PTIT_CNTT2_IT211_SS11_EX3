package com.ra.ptit_cntt2_it211_ss11_ex3;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class ShoppingCartServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CartRepository cartRepository;

    @InjectMocks
    private ShoppingCartService shoppingCartService;

    @Captor
    private ArgumentCaptor<ShoppingCart> cartCaptor;

    private final Long userId = 1L;
    private final Long productId = 100L;
    private Product mockProduct;
    private ShoppingCart mockCart;

    @BeforeEach
    void setUp() {
        mockProduct = new Product(productId, "Sản phẩm X", 100000.0, 10);
        mockCart = new ShoppingCart(userId);
    }

    @Test
    @DisplayName("HP-01: Thêm sản phẩm hoàn toàn mới vào giỏ hàng thành công")
    void addProductToCart_NewItem_Success() {
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(mockCart));
        when(productRepository.findById(productId)).thenReturn(mockProduct);
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ShoppingCart result = shoppingCartService.addProductToCart(userId, productId, 3);

        assertNotNull(result);
        verify(cartRepository).save(cartCaptor.capture());
        ShoppingCart savedCart = cartCaptor.getValue();

        assertEquals(1, savedCart.getItems().size());
        assertEquals(3, savedCart.getItems().get(0).getQuantity());
    }

    @Test
    @DisplayName("HP-02: Thêm sản phẩm đã có sẵn trong giỏ hàng (Cộng dồn số lượng) thành công")
    void addProductToCart_ExistingItem_Success() {
        CartItem existingItem = new CartItem(productId, 2);
        mockCart.addItem(existingItem);

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(mockCart));
        when(productRepository.findById(productId)).thenReturn(mockProduct);
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));
        shoppingCartService.addProductToCart(userId, productId, 5);

        verify(cartRepository).save(cartCaptor.capture());
        ShoppingCart savedCart = cartCaptor.getValue();

        assertEquals(1, savedCart.getItems().size());
        assertEquals(7, savedCart.getItems().get(0).getQuantity());
    }

    @Test
    @DisplayName("HP-03: Cập nhật số lượng sản phẩm trong giỏ hàng thành công")
    void updateProductQuantity_Success() {
        CartItem existingItem = new CartItem(productId, 3);
        mockCart.addItem(existingItem);

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(mockCart));
        when(productRepository.findById(productId)).thenReturn(mockProduct);
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        shoppingCartService.updateProductQuantity(userId, productId, 8);

        verify(cartRepository).save(cartCaptor.capture());
        ShoppingCart savedCart = cartCaptor.getValue();

        assertEquals(8, savedCart.getItems().get(0).getQuantity());
    }

    @Test
    @DisplayName("HP-04: Xóa sản phẩm ra khỏi giỏ hàng thành công")
    void removeProductFromCart_Success() {
        CartItem existingItem = new CartItem(productId, 4);
        mockCart.addItem(existingItem);

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(mockCart));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        shoppingCartService.removeProductFromCart(userId, productId);

        verify(cartRepository).save(cartCaptor.capture());
        ShoppingCart savedCart = cartCaptor.getValue();

        assertTrue(savedCart.getItems().isEmpty());
    }
    @Test
    @DisplayName("UP-01: Thêm sản phẩm thất bại do truyền số lượng <= 0")
    void addProductToCart_QuantityLessThanOrEqualZero_ThrowsException() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            shoppingCartService.addProductToCart(userId, productId, 0);
        });

        assertEquals("Quantity must be positive", exception.getMessage());
        verify(cartRepository, never()).save(any());
    }

    @Test
    @DisplayName("UP-02: Thêm sản phẩm thất bại do không tìm thấy sản phẩm trong hệ thống")
    void addProductToCart_ProductNotFound_ThrowsException() {
        when(productRepository.findById(productId)).thenReturn(null);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            shoppingCartService.addProductToCart(userId, productId, 2);
        });

        assertEquals("Product not found", exception.getMessage());
        verify(cartRepository, never()).save(any());
    }

    @Test
    @DisplayName("UP-03: Thêm sản phẩm thất bại do số lượng yêu cầu vượt quá tồn kho hiện tại")
    void addProductToCart_InsufficientStock_ThrowsException() {
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(mockCart));
        when(productRepository.findById(productId)).thenReturn(mockProduct); // Stock là 10

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> {
            shoppingCartService.addProductToCart(userId, productId, 12);
        });

        assertTrue(exception.getMessage().contains("Not enough stock for product"));
        verify(cartRepository, never()).save(any());
    }

    @Test
    @DisplayName("AP-01: Tự động khởi tạo giỏ hàng mới cho người dùng nếu giỏ hàng chưa tồn tại")
    void addProductToCart_CartNotExists_AutomaticallyCreatesCart() {
        // Giả lập hệ thống chưa có giỏ hàng nào của user này trong DB
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.empty());
        when(productRepository.findById(productId)).thenReturn(mockProduct);
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        shoppingCartService.addProductToCart(userId, productId, 2);
        verify(cartRepository).save(cartCaptor.capture());
        ShoppingCart savedCart = cartCaptor.getValue();

        assertNotNull(savedCart);
        assertEquals(userId, savedCart.getUserId());
        assertEquals(1, savedCart.getItems().size());
        assertEquals(2, savedCart.getItems().get(0).getQuantity());
    }

    @Test
    @DisplayName("AP-02: Cập nhật thất bại do số lượng mới vượt quá tồn kho thực tế bị giảm (Kịch bản phần 1)")
    void updateProductQuantity_ExceedsStockAfterAnotherUserBought_ThrowsException() {
        CartItem existingItem = new CartItem(productId, 5);
        mockCart.addItem(existingItem);
        mockProduct.setStock(2);

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(mockCart));
        when(productRepository.findById(productId)).thenReturn(mockProduct);
        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> {
            shoppingCartService.updateProductQuantity(userId, productId, 7);
        });

        assertTrue(exception.getMessage().contains("Not enough stock for product"));
        verify(cartRepository, never()).save(any());
    }

    @Test
    @DisplayName("AP-03: Thử cố gắng cập nhật/xử lý một sản phẩm trong giỏ mà sản phẩm đó đã bị xóa hoàn toàn khỏi DB")
    void updateProductQuantity_ProductDeletedFromSystem_ThrowsException() {
        CartItem existingItem = new CartItem(productId, 2);
        mockCart.addItem(existingItem);

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(mockCart));
        when(productRepository.findById(productId)).thenReturn(null);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            shoppingCartService.updateProductQuantity(userId, productId, 5);
        });

        assertTrue(exception.getMessage().contains("Product not found in database"));
        verify(cartRepository, never()).save(any());
    }
}
