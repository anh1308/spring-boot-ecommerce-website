package com.fpoly.java5.jpas;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.fpoly.java5.entities.OrderEntity;
import com.fpoly.java5.entities.UserEntity;

@Repository
public interface OrderJPA extends JpaRepository<OrderEntity, Integer> {

    List<OrderEntity> findByUserOrderByCreatedAtDesc(UserEntity user);

    List<OrderEntity> findAllByOrderByCreatedAtDesc();

    List<OrderEntity> findTop5ByOrderByCreatedAtDesc();

    long countByStatus(Integer status);

    // Doanh thu từ đơn đã giao hàng (status 4) + hoàn thành (status 5)
    // Chỉ tính tiền sản phẩm, không cộng phí vận chuyển:
    // - Đơn có subtotal (tổng sp) < 500.000đ thì totalAmount = subtotal + 30.000 (phí ship) → trừ 30.000
    // - Đơn có subtotal >= 500.000đ thì miễn phí ship → giữ nguyên totalAmount
    // Dùng JOIN order_items để tính subtotal chính xác
    @Query("SELECT COALESCE(SUM(sub.itemTotal), 0) FROM (SELECT SUM(oi.price * oi.quantity) AS itemTotal FROM OrderItemEntity oi WHERE oi.order.status = 4 OR oi.order.status = 5 GROUP BY oi.order.orderId) sub")
    Double sumDeliveredRevenue();

    // Tổng doanh thu hợp lệ: tất cả trừ đơn hủy (status 6)
    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM OrderEntity o WHERE o.status <> 6")
    Double sumTotalValidRevenue();

    long countByUserUserId(Integer userId);
}
