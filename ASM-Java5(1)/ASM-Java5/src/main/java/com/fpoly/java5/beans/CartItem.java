package com.fpoly.java5.beans;

import com.fpoly.java5.entities.ProductEntity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CartItem {
    private ProductEntity product;
    private int quantity;
    private String size = "L";
    private String color = "Mặc định";
    private int sizeStock = 0;

    public CartItem(ProductEntity product, int quantity) {
        this.product = product;
        this.quantity = quantity;
    }

    public CartItem(ProductEntity product, int quantity, String size, String color) {
        this.product = product;
        this.quantity = quantity;
        this.size = (size != null && !size.isBlank()) ? size.trim().toUpperCase() : "L";
        this.color = (color != null && !color.isBlank()) ? color.trim() : "Tiêu chuẩn";
    }

    public String getKey() {
        String s = (size != null && !size.isBlank()) ? size.trim().toUpperCase() : "DEFAULT";
        return (product != null && product.getId() != null ? product.getId() : 0) + "_" + s;
    }

    public int getAmount() {
        if (product == null || product.getPrice() == null) {
            return 0;
        }
        return (int) (product.getPrice() * quantity);
    }
}
