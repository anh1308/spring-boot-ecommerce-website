package com.fpoly.java5.entities;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "products")
public class ProductEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "product_id")
    private Integer productId;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "category_id", nullable = false)
    private CategoryEntity category;

    @Column(name = "product_name", nullable = false, length = 200)
    private String productName;

    @Column(name = "description", columnDefinition = "NVARCHAR(MAX)")
    private String description;

    @Column(name = "price", nullable = false, columnDefinition = "DECIMAL(18, 2)")
    private Double price;

    @Column(name = "quantity", nullable = false)
    private Integer quantity = 0;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<ProductSizeEntity> sizes = new ArrayList<>();

    public ProductEntity(Integer productId, CategoryEntity category, String productName, String description, Double price, Integer quantity, String imageUrl, Boolean isActive) {
        this.productId = productId;
        this.category = category;
        this.productName = productName;
        this.description = description;
        this.price = price;
        this.quantity = quantity;
        this.imageUrl = imageUrl;
        this.isActive = isActive;
    }

    @PrePersist
    public void prePersist() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (isActive == null) {
            isActive = true;
        }
        if (quantity == null) {
            quantity = 0;
        }
    }

    // --- Backward & Template Compatibility Helpers ---
    public Integer getId() {
        return productId;
    }

    public void setId(Integer id) {
        this.productId = id;
    }

    public String getName() {
        return productName;
    }

    public void setName(String name) {
        this.productName = name;
    }

    public String getDesc() {
        return description;
    }

    public void setDesc(String desc) {
        this.description = desc;
    }

    public String getImage() {
        return (imageUrl != null && !imageUrl.isBlank()) ? imageUrl : "https://images.unsplash.com/photo-1523381210434-271e8be1f52b?w=600";
    }

    public void setImage(String image) {
        this.imageUrl = image;
    }

    public Integer getCategoryId() {
        return category != null ? category.getCategoryId() : null;
    }

    public Integer getOldPrice() {
        return null;
    }

    public String getBadge() {
        return null;
    }

    public Double getRating() {
        return null;
    }

    public Integer getReviewCount() {
        return null;
    }

    public Integer getStatus() {
        return (isActive != null && isActive) ? 1 : 2;
    }

    public Integer getSizeQuantity(String sizeName) {
        if (sizes == null || sizes.isEmpty()) return 0;
        return sizes.stream()
                .filter(s -> s.getSizeName().equalsIgnoreCase(sizeName))
                .map(ProductSizeEntity::getQuantity)
                .findFirst()
                .orElse(0);
    }
}
