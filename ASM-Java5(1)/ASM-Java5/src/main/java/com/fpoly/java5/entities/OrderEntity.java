package com.fpoly.java5.entities;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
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
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "orders")
public class OrderEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "order_id")
    private Integer orderId;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Column(name = "total_amount", nullable = false, columnDefinition = "DECIMAL(18, 2)")
    private Double totalAmount;

    @Column(name = "status", nullable = false)
    private Integer status = 1;
    // 1: Chờ xác nhận đơn, 2: Cửa hàng đã xác nhận đơn, 3: Đang vận chuyển, 4: Đã giao hàng, 5: Đã hoàn thành (user xác nhận), 6: Đã hủy đơn

    @Column(name = "payment_method", nullable = false)
    private Integer paymentMethod = 0; // 0: COD, 1: VNPAY, 2: MOMO

    @Column(name = "payment_status", nullable = false)
    private Integer paymentStatus = 0; // 0: Chưa thanh toán, 1: Đã thanh toán

    @Column(name = "shipping_name", nullable = false, columnDefinition = "NVARCHAR(100)")
    private String shippingName;

    @Column(name = "shipping_phone", nullable = false, length = 20)
    private String shippingPhone;

    @Column(name = "shipping_address", nullable = false, columnDefinition = "NVARCHAR(255)")
    private String shippingAddress;

    @Column(name = "note", columnDefinition = "NVARCHAR(500)")
    private String note;

    @Column(name = "cancel_reason", columnDefinition = "NVARCHAR(500)")
    private String cancelReason;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<OrderItemEntity> orderItems = new ArrayList<>();

    @PrePersist
    public void prePersist() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        if (updatedAt == null) updatedAt = now;
        if (status == null) status = 1;
        if (paymentMethod == null) paymentMethod = 0;
        if (paymentStatus == null) paymentStatus = 0;
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // --- Helpers for Displaying in Views ---
    public String getFormattedDate() {
        if (createdAt == null) return "";
        return createdAt.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
    }

    public String getStatusText() {
        if (status == null) return "Chờ xác nhận đơn";
        return switch (status) {
            case 2 -> "Cửa hàng đã xác nhận đơn";
            case 3 -> "Đang vận chuyển";
            case 4 -> "Đã giao hàng";
            case 5 -> "Đã hoàn thành";
            case 6 -> "Đã hủy đơn";
            default -> "Chờ xác nhận đơn"; // 1
        };
    }

    public String getStatusBadgeClass() {
        if (status == null) return "bg-warning text-dark";
        return switch (status) {
            case 2 -> "bg-info text-dark";
            case 3 -> "bg-primary text-white";
            case 4 -> "bg-secondary text-white";
            case 5 -> "bg-success text-white";
            case 6 -> "bg-danger text-white";
            default -> "bg-warning text-dark"; // 1
        };
    }

    public String getPaymentMethodText() {
        if (paymentMethod == null) return "COD";
        return switch (paymentMethod) {
            case 1 -> "VNPay";
            case 2 -> "MoMo";
            default -> "Thanh toán khi nhận hàng (COD)";
        };
    }

    public String getPaymentStatusText() {
        return (paymentStatus != null && paymentStatus == 1) ? "Đã thanh toán" : "Chưa thanh toán";
    }

    // Kiểm tra có thể hủy bởi user không (Chỉ khi: Chờ xác nhận đơn = 1)
    public boolean isCancellableByUser() {
        return status != null && status == 1;
    }

    // Kiểm tra có thể xác nhận nhận hàng bởi user không (Chỉ khi: Đã giao hàng = 4)
    public boolean isConfirmableByUser() {
        return status != null && status == 4;
    }

    // Kiểm tra có thể hủy bởi admin không
    // Admin được hủy khi: Chờ xác nhận đơn (1) hoặc Cửa hàng đang xác nhận đơn (2)
    // Từ trạng thái 3 (Đang vận chuyển) trở lên không được hủy
    public boolean isCancellableByAdmin() {
        return status != null && (status == 1 || status == 2);
    }

    // Tính phí vận chuyển của đơn hàng (subtotal < 500000 thì ship 30000, ngược lại miễn phí)
    public double getShippingFee() {
        if (orderItems == null || orderItems.isEmpty()) return 0;
        double subtotal = orderItems.stream()
                .mapToDouble(item -> item.getPrice() != null && item.getQuantity() != null
                        ? item.getPrice() * item.getQuantity() : 0)
                .sum();
        return subtotal < 500000 ? 30000 : 0;
    }

    // Tổng tiền sản phẩm (không gồm phí vận chuyển)
    public double getSubtotal() {
        if (orderItems == null || orderItems.isEmpty()) return 0;
        return orderItems.stream()
                .mapToDouble(item -> item.getPrice() != null && item.getQuantity() != null
                        ? item.getPrice() * item.getQuantity() : 0)
                .sum();
    }
}
