package com.fpoly.java5.services;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.fpoly.java5.beans.CartItem;
import com.fpoly.java5.entities.ProductEntity;

import jakarta.servlet.http.HttpSession;

@Service
public class CartService {

    public static final String SESSION_KEY_CART = "SESSION_CART";

    @Autowired
    private HttpSession session;

    /**
     * Tạo khóa định danh riêng biệt cho từng biến thể (Sản phẩm + Size)
     */
    public String makeKey(Integer productId, String size) {
        String s = (size != null && !size.isBlank()) ? size.trim().toUpperCase() : "DEFAULT";
        return (productId != null ? productId : 0) + "_" + s;
    }

    @SuppressWarnings("unchecked")
    public Map<String, CartItem> getCartMap() {
        Object rawCart = session.getAttribute(SESSION_KEY_CART);
        Map<String, CartItem> cart = new LinkedHashMap<>();
        if (rawCart instanceof Map<?, ?> rawMap) {
            for (Map.Entry<?, ?> entry : rawMap.entrySet()) {
                if (entry.getValue() instanceof CartItem item) {
                    cart.put(item.getKey(), item);
                }
            }
        }
        session.setAttribute(SESSION_KEY_CART, cart);
        return cart;
    }

    public List<CartItem> getItems() {
        return new ArrayList<>(getCartMap().values());
    }

    /**
     * Thêm sản phẩm vào giỏ hàng: Phân tách rõ từng Size (ví dụ Áo size M và Áo size L là 2 món riêng biệt)
     */
    public void add(ProductEntity product, int quantity, String size, String color) {
        if (product == null) return;
        Map<String, CartItem> cart = getCartMap();
        String s = (size != null && !size.isBlank()) ? size.trim().toUpperCase() : "L";
        String c = (color != null && !color.isBlank()) ? color.trim() : "Tiêu chuẩn";
        String key = makeKey(product.getId(), s);

        CartItem item = cart.get(key);
        if (item == null) {
            item = new CartItem(product, quantity, s, c);
            cart.put(key, item);
        } else {
            // Đúng cùng sản phẩm VÀ cùng size thì mới cộng dồn số lượng
            item.setQuantity(item.getQuantity() + quantity);
        }
    }

    public void update(String key, int quantity) {
        Map<String, CartItem> cart = getCartMap();
        if (cart.containsKey(key)) {
            if (quantity <= 0) {
                cart.remove(key);
            } else {
                cart.get(key).setQuantity(quantity);
            }
        }
    }

    public void update(int productId, int quantity) {
        Map<String, CartItem> cart = getCartMap();
        for (Map.Entry<String, CartItem> entry : cart.entrySet()) {
            if (entry.getValue().getProduct() != null && entry.getValue().getProduct().getId().equals(productId)) {
                if (quantity <= 0) {
                    cart.remove(entry.getKey());
                } else {
                    entry.getValue().setQuantity(quantity);
                }
                break;
            }
        }
    }

    public void remove(String key) {
        getCartMap().remove(key);
    }

    public void remove(int productId) {
        Map<String, CartItem> cart = getCartMap();
        cart.entrySet().removeIf(entry -> entry.getValue().getProduct() != null && entry.getValue().getProduct().getId().equals(productId));
    }

    public void clear() {
        getCartMap().clear();
    }

    public int getCount() {
        return getCartMap().values().stream().mapToInt(CartItem::getQuantity).sum();
    }

    public int getTotalAmount() {
        return getCartMap().values().stream().mapToInt(CartItem::getAmount).sum();
    }
}
