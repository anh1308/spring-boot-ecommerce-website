package com.fpoly.java5.services;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fpoly.java5.beans.CartItem;
import com.fpoly.java5.beans.CheckoutBean;
import com.fpoly.java5.entities.OrderEntity;
import com.fpoly.java5.entities.OrderItemEntity;
import com.fpoly.java5.entities.ProductEntity;
import com.fpoly.java5.entities.ProductSizeEntity;
import com.fpoly.java5.entities.UserEntity;
import com.fpoly.java5.jpas.OrderItemJPA;
import com.fpoly.java5.jpas.OrderJPA;
import com.fpoly.java5.jpas.ProductJPA;
import com.fpoly.java5.jpas.ProductSizeJPA;

@Service
@Transactional
public class OrderService {

    @Autowired
    private OrderJPA orderRepository;

    @Autowired
    private OrderItemJPA orderItemRepository;

    @Autowired
    private ProductJPA productRepository;

    @Autowired
    private ProductSizeJPA productSizeRepository;

    @Autowired
    private CartService cartService;

    public static final int FREE_SHIPPING_THRESHOLD = 500000;
    public static final int DEFAULT_SHIPPING_FEE = 30000;

    public List<OrderEntity> getAllOrders() {
        return orderRepository.findAllByOrderByCreatedAtDesc();
    }

    public List<OrderEntity> getUserOrders(UserEntity user) {
        if (user == null) return List.of();
        return orderRepository.findByUserOrderByCreatedAtDesc(user);
    }

    public Optional<OrderEntity> getOrderById(Integer id) {
        if (id == null) return Optional.empty();
        return orderRepository.findById(id);
    }

    public List<OrderItemEntity> getOrderItems(OrderEntity order) {
        if (order == null) return List.of();
        return orderItemRepository.findByOrder(order);
    }

    public double calculateSubtotal(List<OrderItemEntity> items) {
        if (items == null || items.isEmpty()) return 0.0;
        return items.stream().mapToDouble(OrderItemEntity::getCalculatedTotal).sum();
    }

    public double calculateShippingFee(double subtotal) {
        return (subtotal >= FREE_SHIPPING_THRESHOLD || subtotal <= 0) ? 0.0 : DEFAULT_SHIPPING_FEE;
    }

    public void refreshCheckoutProducts(List<CartItem> items) {
        if (items == null) return;
        for (CartItem item : items) {
            if (item == null || item.getProduct() == null) continue;
            productRepository.findById(item.getProduct().getId()).ifPresent(item::setProduct);
        }
    }

    public String findStockError(List<CartItem> items) {
        if (items == null || items.isEmpty()) return null;
        for (CartItem item : items) {
            if (item == null || item.getProduct() == null) {
                return "Giỏ hàng có sản phẩm không hợp lệ. Vui lòng kiểm tra lại.";
            }
            ProductEntity product = item.getProduct();
            if (!Boolean.TRUE.equals(product.getIsActive())) {
                return "Sản phẩm \"" + product.getName() + "\" không còn được bán.";
            }

            int availableQuantity = 0;
            String sizeName = item.getSize();
            if (sizeName != null && !sizeName.isBlank()) {
                availableQuantity = productSizeRepository.findByProductProductIdAndSizeName(product.getId(), sizeName.trim())
                        .map(ProductSizeEntity::getQuantity)
                        .orElse(product.getQuantity() != null ? product.getQuantity() : 0);
            } else {
                availableQuantity = product.getQuantity() != null ? product.getQuantity() : 0;
            }

            if (availableQuantity <= 0) {
                String sizeLabel = (sizeName != null && !sizeName.isBlank()) ? " (Size " + sizeName + ")" : "";
                return "Sản phẩm \"" + product.getName() + "\"" + sizeLabel + " đã hết hàng.";
            }
            if (item.getQuantity() > availableQuantity) {
                String sizeLabel = (sizeName != null && !sizeName.isBlank()) ? " (Size " + sizeName + ")" : "";
                return "Sản phẩm \"" + product.getName() + "\"" + sizeLabel + " hiện chỉ còn "
                        + availableQuantity + " sản phẩm. Vui lòng giảm số lượng.";
            }
        }
        return null;
    }

    public boolean hasUnavailableStock(List<CartItem> items) {
        return findStockError(items) != null;
    }

    /**
     * Tạo đơn đặt hàng, trừ tồn kho chính xác theo size và tổng, lưu chi tiết đơn hàng
     */
    public OrderEntity placeOrder(UserEntity user, CheckoutBean checkoutBean, List<CartItem> checkoutItems, Boolean isBuyNow) {
        if (user == null || checkoutBean == null || checkoutItems == null || checkoutItems.isEmpty()) {
            throw new IllegalArgumentException("Dữ liệu đơn hàng không hợp lệ.");
        }

        // 1. Kiểm tra tồn kho trước khi thực hiện
        String stockError = findStockError(checkoutItems);
        if (stockError != null) {
            throw new IllegalStateException(stockError);
        }

        // 2. Trừ tồn kho cả trong bảng product_sizes và products
        for (CartItem item : checkoutItems) {
            ProductEntity currentProduct = item.getProduct();
            if (currentProduct != null) {
                if (item.getSize() != null && !item.getSize().isBlank()) {
                    productSizeRepository.findByProductProductIdAndSizeName(currentProduct.getId(), item.getSize().trim())
                        .ifPresent(sizeEntity -> {
                            sizeEntity.setQuantity(Math.max(0, sizeEntity.getQuantity() - item.getQuantity()));
                            productSizeRepository.save(sizeEntity);
                        });
                }
                productRepository.findById(currentProduct.getId()).ifPresent(p -> {
                    p.setQuantity(Math.max(0, (p.getQuantity() != null ? p.getQuantity() : 0) - item.getQuantity()));
                    productRepository.save(p);
                });
            }
        }

        // 3. Tính toán tổng tiền
        int subtotal = checkoutItems.stream().mapToInt(CartItem::getAmount).sum();
        int shippingFee = (subtotal >= FREE_SHIPPING_THRESHOLD || checkoutItems.isEmpty()) ? 0 : DEFAULT_SHIPPING_FEE;
        double total = subtotal + shippingFee;

        int paymentMethod = "vnpay".equalsIgnoreCase(checkoutBean.getPaymentMethod()) ? 1 : 
                           ("card".equalsIgnoreCase(checkoutBean.getPaymentMethod()) ? 2 : 0);

        OrderEntity order = new OrderEntity();
        order.setUser(user);
        order.setTotalAmount(total);
        order.setStatus(1); // 1: Chờ xác nhận
        order.setPaymentMethod(paymentMethod);
        order.setPaymentStatus(0); // 0: Chưa thanh toán
        order.setShippingName(checkoutBean.getFullname().trim());
        order.setShippingPhone(checkoutBean.getPhone().trim());
        order.setShippingAddress(checkoutBean.getAddress().trim());
        order.setNote(checkoutBean.getNote() != null ? checkoutBean.getNote().trim() : null);
        order.setCreatedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());

        OrderEntity savedOrder = orderRepository.save(order);

        // 4. Lưu chi tiết từng sản phẩm vào order_items
        for (CartItem item : checkoutItems) {
            ProductEntity product = item.getProduct();
            if (product != null) {
                OrderItemEntity orderItem = new OrderItemEntity();
                orderItem.setOrder(savedOrder);
                orderItem.setProduct(product);
                orderItem.setPrice(product.getPrice());
                orderItem.setQuantity(item.getQuantity());
                orderItem.setSizeName(item.getSize());
                orderItemRepository.save(orderItem);
            }
        }

        // 5. Nếu mua từ giỏ hàng, xóa các món đã mua
        if (!Boolean.TRUE.equals(isBuyNow)) {
            for (CartItem item : checkoutItems) {
                if (item.getKey() != null) {
                    cartService.remove(item.getKey());
                } else if (item.getProduct() != null) {
                    cartService.remove(item.getProduct().getId());
                }
            }
        }

        return savedOrder;
    }

    /**
     * Khách hàng hủy đơn hàng (chỉ cho phép khi đơn ở trạng thái 1: Chờ xác nhận)
     */
    public void userCancelOrder(Integer orderId, UserEntity user, String reason) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng #" + orderId + "!"));

        if (!order.getUser().getUserId().equals(user.getUserId())) {
            throw new SecurityException("Bạn không có quyền hủy đơn hàng này!");
        }

        if (order.getStatus() != 1) {
            throw new IllegalStateException("Đơn hàng đang ở trạng thái \"" + order.getStatusText() + "\". Chỉ được hủy khi đơn Chờ xác nhận.");
        }

        order.setStatus(6);
        order.setCancelReason((reason != null && !reason.trim().isEmpty()) ? reason.trim() : "Khách hàng hủy đơn");
        order.setUpdatedAt(LocalDateTime.now());
        orderRepository.save(order);
    }

    /**
     * Khách hàng xác nhận đã nhận hàng (khi status == 4)
     */
    public void confirmReceived(Integer orderId, UserEntity user) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng #" + orderId + "!"));

        if (!order.getUser().getUserId().equals(user.getUserId())) {
            throw new SecurityException("Bạn không có quyền xác nhận đơn hàng này!");
        }

        if (order.getStatus() != 4) {
            throw new IllegalStateException("Chỉ được xác nhận khi đơn hàng đã được giao (trạng thái 4).");
        }

        order.setStatus(5); // 5: Đã hoàn thành
        order.setUpdatedAt(LocalDateTime.now());
        orderRepository.save(order);
    }

    /**
     * Admin cập nhật trạng thái đơn hàng (tuần tự 1 -> 2 -> 3 -> 4)
     */
    public void adminUpdateStatus(Integer orderId, int newStatus) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng #" + orderId + "!"));

        if (!isValidProgressTransition(order.getStatus(), newStatus)) {
            throw new IllegalStateException("Chuyển đổi trạng thái từ \"" + order.getStatusText() + "\" sang mã " + newStatus + " không hợp lệ!");
        }

        order.setStatus(newStatus);
        order.setUpdatedAt(LocalDateTime.now());
        orderRepository.save(order);
    }

    /**
     * Admin hủy đơn hàng (chỉ khi status == 1 hoặc status == 2)
     */
    public void adminCancelOrder(Integer orderId, String reason) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng #" + orderId + "!"));

        if (order.getStatus() != 1 && order.getStatus() != 2) {
            throw new IllegalStateException("Không thể hủy đơn khi đã vận chuyển hoặc đã xử lý xong!");
        }

        order.setStatus(6);
        order.setCancelReason((reason != null && !reason.trim().isEmpty()) ? reason.trim() : "Hủy bởi Quản trị viên");
        order.setUpdatedAt(LocalDateTime.now());
        orderRepository.save(order);
    }

    public boolean isValidProgressTransition(int from, int to) {
        return switch (from) {
            case 1 -> to == 2;  // Chờ xác nhận đơn → Cửa hàng đã xác nhận đơn
            case 2 -> to == 3;  // Cửa hàng đã xác nhận đơn → Đang vận chuyển
            case 3 -> to == 4;  // Đang vận chuyển → Đã giao hàng
            default -> false;
        };
    }

    public long countTotalOrders() {
        return orderRepository.count();
    }

    public double getDeliveredRevenue() {
        Double revenue = orderRepository.sumDeliveredRevenue();
        return revenue != null ? revenue : 0.0;
    }
}
