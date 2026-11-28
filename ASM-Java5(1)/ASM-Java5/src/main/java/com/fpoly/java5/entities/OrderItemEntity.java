package com.fpoly.java5.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "order_items")
public class OrderItemEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "order_item_id")
    private Integer orderItemId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private OrderEntity order;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "product_id", nullable = false)
    private ProductEntity product;

    @Column(name = "price", nullable = false, columnDefinition = "DECIMAL(18, 2)")
    private Double price;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    @Column(name = "size_name", length = 50)
    private String sizeName;

    @Column(name = "total_price", insertable = false, updatable = false, columnDefinition = "DECIMAL(18, 2)")
    private Double totalPrice;

    public OrderItemEntity(OrderEntity order, ProductEntity product, Double price, Integer quantity) {
        this.order = order;
        this.product = product;
        this.price = price;
        this.quantity = quantity;
    }

    public OrderItemEntity(OrderEntity order, ProductEntity product, Double price, Integer quantity, String sizeName) {
        this.order = order;
        this.product = product;
        this.price = price;
        this.quantity = quantity;
        this.sizeName = sizeName;
    }

    public Double getCalculatedTotal() {
        if (price == null || quantity == null) return 0.0;
        return price * quantity;
    }
}
