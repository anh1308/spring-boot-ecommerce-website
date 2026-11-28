package com.fpoly.java5.controllers;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.Errors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.fpoly.java5.beans.CartItem;
import com.fpoly.java5.beans.CheckoutBean;
import com.fpoly.java5.entities.OrderEntity;
import com.fpoly.java5.entities.OrderItemEntity;
import com.fpoly.java5.entities.UserEntity;
import com.fpoly.java5.services.CartService;
import com.fpoly.java5.services.OrderService;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/order")
public class OrderController {

    @Autowired
    private CartService cartService;

    @Autowired
    private OrderService orderService;

    // Xử lý chọn sản phẩm từ giỏ hàng để tiến hành thanh toán
    @PostMapping("/checkout-selected")
    public String checkoutSelected(
            @RequestParam(value = "selectedKeys", required = false) List<String> selectedKeys,
            @RequestParam(value = "selectedIds", required = false) List<Integer> selectedIds,
            HttpSession session,
            RedirectAttributes ra) {

        UserEntity currentUser = (UserEntity) session.getAttribute("userObj");
        if (currentUser == null) {
            session.setAttribute("authError", "Vui lòng đăng nhập để thanh toán!");
            session.setAttribute("SECURITY_REDIRECT_URL", "/cart/view");
            return "redirect:/account/login";
        }

        boolean hasKeys = selectedKeys != null && !selectedKeys.isEmpty();
        boolean hasIds = selectedIds != null && !selectedIds.isEmpty();

        if (!hasKeys && !hasIds) {
            ra.addFlashAttribute("cartMessage", "Vui lòng chọn ít nhất 1 sản phẩm trong giỏ hàng để thanh toán!");
            ra.addFlashAttribute("cartMessageType", "warning");
            return "redirect:/cart/view";
        }

        List<CartItem> allItems = cartService.getItems();
        List<CartItem> selectedItems;
        if (hasKeys) {
            selectedItems = allItems.stream()
                    .filter(item -> selectedKeys.contains(item.getKey()))
                    .collect(Collectors.toList());
        } else {
            selectedItems = allItems.stream()
                    .filter(item -> item.getProduct() != null && selectedIds.contains(item.getProduct().getId()))
                    .collect(Collectors.toList());
        }

        if (selectedItems.isEmpty()) {
            ra.addFlashAttribute("cartMessage", "Không tìm thấy sản phẩm hợp lệ đã chọn!");
            ra.addFlashAttribute("cartMessageType", "danger");
            return "redirect:/cart/view";
        }

        session.setAttribute("CHECKOUT_ITEMS", selectedItems);
        session.setAttribute("IS_BUY_NOW", false);

        return "redirect:/order/checkout";
    }

    // Trang điền thông tin thanh toán
    @GetMapping("/checkout")
    public String checkout(Model model, HttpSession session) {
        UserEntity currentUser = (UserEntity) session.getAttribute("userObj");
        if (currentUser == null) {
            session.setAttribute("SECURITY_REDIRECT_URL", "/order/checkout");
            return "redirect:/account/login";
        }

        @SuppressWarnings("unchecked")
        List<CartItem> checkoutItems = (List<CartItem>) session.getAttribute("CHECKOUT_ITEMS");

        if (checkoutItems == null || checkoutItems.isEmpty()) {
            checkoutItems = cartService.getItems();
            if (checkoutItems.isEmpty()) {
                return "redirect:/cart/view";
            }
            session.setAttribute("CHECKOUT_ITEMS", checkoutItems);
            session.setAttribute("IS_BUY_NOW", false);
        }

        orderService.refreshCheckoutProducts(checkoutItems);
        model.addAttribute("stockError", orderService.findStockError(checkoutItems));
        model.addAttribute("stockUnavailable", orderService.hasUnavailableStock(checkoutItems));

        CheckoutBean bean = new CheckoutBean();
        bean.setFullname(currentUser.getFullName());
        bean.setPhone(currentUser.getPhone());
        bean.setAddress(currentUser.getAddress());
        bean.setPaymentMethod("cod");

        model.addAttribute("checkoutBean", bean);
        populateCheckoutSummary(model, checkoutItems);

        return "order/checkout";
    }

    // Xử lý gửi đơn đặt hàng
    @PostMapping("/checkout")
    public String handleCheckout(
            Model model,
            @Valid @ModelAttribute("checkoutBean") CheckoutBean checkoutBean,
            Errors errors,
            HttpSession session) {

        UserEntity user = (UserEntity) session.getAttribute("userObj");
        if (user == null) {
            session.setAttribute("authError", "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại!");
            session.setAttribute("SECURITY_REDIRECT_URL", "/order/checkout");
            return "redirect:/account/login";
        }

        @SuppressWarnings("unchecked")
        List<CartItem> checkoutItems = (List<CartItem>) session.getAttribute("CHECKOUT_ITEMS");
        if (checkoutItems == null || checkoutItems.isEmpty()) {
            return "redirect:/cart/view";
        }

        orderService.refreshCheckoutProducts(checkoutItems);

        if (errors.hasErrors()) {
            populateCheckoutSummary(model, checkoutItems);
            model.addAttribute("stockError", orderService.findStockError(checkoutItems));
            model.addAttribute("stockUnavailable", orderService.hasUnavailableStock(checkoutItems));
            return "order/checkout";
        }

        Boolean isBuyNow = (Boolean) session.getAttribute("IS_BUY_NOW");

        try {
            // Nghiệp vụ kiểm tra tồn kho, trừ kho và tạo đơn được gói gọn trong OrderService
            OrderEntity savedOrder = orderService.placeOrder(user, checkoutBean, checkoutItems, isBuyNow);

            // Xóa phiên thanh toán tạm
            session.removeAttribute("CHECKOUT_ITEMS");
            session.removeAttribute("IS_BUY_NOW");

            return "redirect:/order/success/" + savedOrder.getOrderId();
        } catch (IllegalStateException | IllegalArgumentException e) {
            model.addAttribute("stockError", e.getMessage());
            populateCheckoutSummary(model, checkoutItems);
            return "order/checkout";
        }
    }

    // Trang xác nhận đơn hàng thành công
    @GetMapping("/success/{orderId}")
    public String orderSuccess(@PathVariable("orderId") Integer orderId, Model model) {
        OrderEntity order = orderService.getOrderById(orderId).orElse(null);
        if (order == null) {
            return "redirect:/home";
        }

        List<OrderItemEntity> items = orderService.getOrderItems(order);
        double subtotal = orderService.calculateSubtotal(items);
        double shippingFee = orderService.calculateShippingFee(subtotal);

        model.addAttribute("order", order);
        model.addAttribute("orderItems", items);
        model.addAttribute("subtotal", subtotal);
        model.addAttribute("shippingFee", shippingFee);
        return "order/success";
    }

    // Xem lịch sử đơn mua của người dùng
    @GetMapping({"/history", "/my-orders"})
    public String orderHistory(Model model, HttpSession session) {
        UserEntity currentUser = (UserEntity) session.getAttribute("userObj");
        if (currentUser == null) {
            session.setAttribute("SECURITY_REDIRECT_URL", "/order/history");
            return "redirect:/account/login";
        }

        List<OrderEntity> orders = orderService.getUserOrders(currentUser);
        model.addAttribute("orders", orders);
        return "order/history";
    }

    // ===================== CHỨC NĂNG HỦY ĐƠN HÀNG (USER) =====================
    @PostMapping("/cancel/{orderId}")
    public String cancelOrder(
            @PathVariable("orderId") Integer orderId,
            @RequestParam(value = "reason", required = false) String reason,
            HttpSession session,
            RedirectAttributes ra) {

        UserEntity user = (UserEntity) session.getAttribute("userObj");
        if (user == null) {
            session.setAttribute("SECURITY_REDIRECT_URL", "/order/history");
            return "redirect:/account/login";
        }

        try {
            orderService.userCancelOrder(orderId, user, reason);
            ra.addFlashAttribute("orderMessage", "Đã hủy đơn hàng #" + orderId + " thành công!");
            ra.addFlashAttribute("orderMessageType", "success");
        } catch (SecurityException se) {
            ra.addFlashAttribute("orderMessage", se.getMessage());
            ra.addFlashAttribute("orderMessageType", "danger");
        } catch (Exception e) {
            ra.addFlashAttribute("orderMessage", e.getMessage());
            ra.addFlashAttribute("orderMessageType", "warning");
        }

        return "redirect:/order/history";
    }

    // ===================== CHỨC NĂNG XÁC NHẬN NHẬN HÀNG (USER) =====================
    @PostMapping("/confirm/{orderId}")
    public String confirmReceived(
            @PathVariable("orderId") Integer orderId,
            HttpSession session,
            RedirectAttributes ra) {

        UserEntity user = (UserEntity) session.getAttribute("userObj");
        if (user == null) {
            session.setAttribute("SECURITY_REDIRECT_URL", "/order/history");
            return "redirect:/account/login";
        }

        try {
            orderService.confirmReceived(orderId, user);
            ra.addFlashAttribute("orderMessage", "Xác nhận nhận hàng thành công! Cảm ơn bạn đã mua sắm tại GenZ.");
            ra.addFlashAttribute("orderMessageType", "success");
        } catch (SecurityException se) {
            ra.addFlashAttribute("orderMessage", se.getMessage());
            ra.addFlashAttribute("orderMessageType", "danger");
        } catch (Exception e) {
            ra.addFlashAttribute("orderMessage", e.getMessage());
            ra.addFlashAttribute("orderMessageType", "warning");
        }

        return "redirect:/order/history";
    }

    private void populateCheckoutSummary(Model model, List<CartItem> items) {
        int subtotal = items.stream().mapToInt(CartItem::getAmount).sum();
        int shippingFee = (subtotal >= OrderService.FREE_SHIPPING_THRESHOLD || items.isEmpty()) ? 0 : OrderService.DEFAULT_SHIPPING_FEE;
        int grandTotal = subtotal + shippingFee;

        model.addAttribute("cartItems", items);
        model.addAttribute("subtotal", subtotal);
        model.addAttribute("shippingFee", shippingFee);
        model.addAttribute("totalAmount", grandTotal);
    }
}
