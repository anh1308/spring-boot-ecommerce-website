package com.fpoly.java5.controllers;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.fpoly.java5.entities.OrderEntity;
import com.fpoly.java5.entities.OrderItemEntity;
import com.fpoly.java5.services.OrderService;

@Controller
@RequestMapping("/admin")
public class AdminOrderController {

    @Autowired
    private OrderService orderService;

    // ===== DANH SÁCH ĐƠN HÀNG =====
    @GetMapping("/orders")
    public String orderList(Model model) {
        model.addAttribute("orders", orderService.getAllOrders());
        return "admin/order/list";
    }

    // ===== CHI TIẾT ĐƠN HÀNG =====
    @GetMapping("/order/detail/{id}")
    public String orderDetail(@PathVariable("id") Integer id, Model model, RedirectAttributes ra) {
        OrderEntity order = orderService.getOrderById(id).orElse(null);
        if (order == null) {
            ra.addFlashAttribute("message", "Không tìm thấy đơn hàng #" + id + "!");
            ra.addFlashAttribute("messageType", "warning");
            return "redirect:/admin/orders";
        }

        List<OrderItemEntity> items = orderService.getOrderItems(order);
        double subtotal = orderService.calculateSubtotal(items);
        double shippingFee = orderService.calculateShippingFee(subtotal);

        model.addAttribute("order", order);
        model.addAttribute("orderItems", items);
        model.addAttribute("subtotal", subtotal);
        model.addAttribute("shippingFee", shippingFee);
        return "admin/order/detail";
    }

    // ===== CẬP NHẬT TRẠNG THÁI ĐƠN HÀNG (ADMIN) =====
    @PostMapping("/order/status/{id}")
    public String updateOrderStatus(
            @PathVariable("id") Integer id,
            @RequestParam("status") Integer newStatus,
            RedirectAttributes ra) {

        try {
            orderService.adminUpdateStatus(id, newStatus);
            ra.addFlashAttribute("message", "Cập nhật trạng thái đơn hàng #" + id + " thành công!");
            ra.addFlashAttribute("messageType", "success");
        } catch (IllegalArgumentException | IllegalStateException e) {
            ra.addFlashAttribute("message", e.getMessage());
            ra.addFlashAttribute("messageType", "danger");
        }

        return "redirect:/admin/order/detail/" + id;
    }

    // ===== HỦY ĐƠN HÀNG (ADMIN) =====
    @PostMapping("/order/cancel/{id}")
    public String adminCancelOrder(
            @PathVariable("id") Integer id,
            @RequestParam(value = "reason", required = false) String reason,
            RedirectAttributes ra) {

        try {
            orderService.adminCancelOrder(id, reason);
            ra.addFlashAttribute("message", "Đã hủy đơn hàng #" + id + " thành công!");
            ra.addFlashAttribute("messageType", "success");
        } catch (IllegalArgumentException | IllegalStateException e) {
            ra.addFlashAttribute("message", e.getMessage());
            ra.addFlashAttribute("messageType", "danger");
        }

        return "redirect:/admin/order/detail/" + id;
    }
}
