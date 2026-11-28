package com.fpoly.java5.controllers;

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

import com.fpoly.java5.beans.UserBean;
import com.fpoly.java5.entities.UserEntity;
import com.fpoly.java5.services.UserService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/admin")
public class AdminUserController {

    @Autowired
    private UserService userService;

    // 1. Danh sách người dùng
    @GetMapping({"/users", "/user/list"})
    public String userList(Model model) {
        model.addAttribute("users", userService.getAllUsers());
        return "admin/user/list";
    }

    // 2. Chuyển trang form thêm người dùng
    @GetMapping({"/user/create", "/user/form", "/users/create"})
    public String createUserForm(Model model) {
        model.addAttribute("user", new UserBean());
        model.addAttribute("isEdit", false);
        model.addAttribute("isAdmin", false);
        return "admin/user/form";
    }

    // 3. Form sửa người dùng
    @GetMapping("/user/edit/{id}")
    public String editUserForm(@PathVariable("id") Integer id, Model model, RedirectAttributes redirectAttributes) {
        UserEntity u = userService.getUserById(id).orElse(null);
        if (u == null) {
            redirectAttributes.addFlashAttribute("message", "Không tìm thấy người dùng #" + id + "!");
            redirectAttributes.addFlashAttribute("messageType", "warning");
            return "redirect:/admin/users";
        }
        UserBean bean = new UserBean();
        bean.setId(u.getUserId());
        bean.setFullName(u.getFullName());
        bean.setEmail(u.getEmail());
        bean.setPhone(u.getPhone());
        bean.setAddress(u.getAddress());
        bean.setRole(u.getRole());
        bean.setIsActive(u.getIsActive());
        bean.setLockReason(u.getLockReason());

        model.addAttribute("user", bean);
        model.addAttribute("isEdit", true);
        model.addAttribute("isAdmin", u.isAdmin());
        model.addAttribute("userId", id);
        return "admin/user/form";
    }

    // 4. Xử lý Thêm người dùng với Bean Validation
    @PostMapping("/user/create")
    public String saveUser(
            Model model,
            @Valid @ModelAttribute("user") UserBean bean,
            Errors errors,
            RedirectAttributes redirectAttributes) {

        String passwordError = bean.getPasswordError(false);
        if (passwordError != null && !passwordError.isEmpty()) {
            model.addAttribute("passwordError", passwordError);
        }

        if (bean.getEmail() != null && userService.existsByEmail(bean.getEmail())) {
            model.addAttribute("emailExistsError", "Email \"" + bean.getEmail() + "\" đã tồn tại trên hệ thống!");
        }

        if (errors.hasErrors() || (passwordError != null && !passwordError.isEmpty()) || model.containsAttribute("emailExistsError")) {
            model.addAttribute("isEdit", false);
            model.addAttribute("isAdmin", false);
            return "admin/user/form";
        }

        try {
            UserEntity user = userService.createUser(bean);
            redirectAttributes.addFlashAttribute("message", "Đã thêm khách hàng \"" + user.getFullName() + "\" thành công!");
            redirectAttributes.addFlashAttribute("messageType", "success");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "danger");
        }

        return "redirect:/admin/users";
    }

    // 5. Xử lý Cập nhật người dùng:
    // - Tài khoản Admin: cho phép cập nhật Họ và tên, SĐT, Địa chỉ.
    // - Tài khoản Khách hàng: chỉ được phép cập nhật Trạng thái hoạt động.
    @PostMapping("/user/edit/{id}")
    public String updateUser(
            @PathVariable("id") Integer id,
            @ModelAttribute("user") UserBean bean,
            Errors errors,
            Model model,
            RedirectAttributes redirectAttributes) {

        UserEntity existing = userService.getUserById(id).orElse(null);
        if (existing == null) {
            redirectAttributes.addFlashAttribute("message", "Không tìm thấy tài khoản #" + id + "!");
            redirectAttributes.addFlashAttribute("messageType", "danger");
            return "redirect:/admin/users";
        }

        boolean editingAdmin = existing.isAdmin();

        if (editingAdmin) {
            // Cho phép cập nhật họ tên, SĐT, địa chỉ của tài khoản Admin
            if (bean.getFullName() == null || bean.getFullName().trim().isEmpty()) {
                errors.rejectValue("fullName", "error.fullName", "Họ và tên không được bỏ trống");
            }
            if (bean.getPhone() == null || !bean.getPhone().trim().matches("^(0[3|5|7|8|9])[0-9]{8}$")) {
                errors.rejectValue("phone", "error.phone", "Số điện thoại phải gồm 10 chữ số (bắt đầu bằng 03, 05, 07, 08, 09)");
            }
            if (bean.getAddress() == null || bean.getAddress().trim().isEmpty()) {
                errors.rejectValue("address", "error.address", "Địa chỉ không được bỏ trống");
            }

            if (errors.hasErrors()) {
                bean.setId(id);
                bean.setEmail(existing.getEmail());
                bean.setRole(existing.getRole());
                bean.setIsActive(existing.getIsActive());
                model.addAttribute("isEdit", true);
                model.addAttribute("isAdmin", true);
                model.addAttribute("userId", id);
                return "admin/user/form";
            }

            try {
                userService.updateAdminInfo(id, bean.getFullName(), bean.getPhone(), bean.getAddress());
                redirectAttributes.addFlashAttribute("message", "Đã cập nhật họ và tên, số điện thoại, địa chỉ của tài khoản Admin thành công!");
                redirectAttributes.addFlashAttribute("messageType", "success");
            } catch (Exception e) {
                redirectAttributes.addFlashAttribute("message", e.getMessage());
                redirectAttributes.addFlashAttribute("messageType", "danger");
            }

            return "redirect:/admin/users";
        } else {
            // Tài khoản Khách hàng: Admin chỉ được cập nhật trạng thái hoạt động
            try {
                Boolean targetStatus = bean.getIsActive() != null ? bean.getIsActive() : existing.getIsActive();
                userService.updateUserStatus(id, targetStatus);
                redirectAttributes.addFlashAttribute("message", "Đã cập nhật trạng thái tài khoản #" + id + " thành công!");
                redirectAttributes.addFlashAttribute("messageType", "success");
            } catch (Exception e) {
                redirectAttributes.addFlashAttribute("message", e.getMessage());
                redirectAttributes.addFlashAttribute("messageType", "danger");
            }

            return "redirect:/admin/users";
        }
    }

    // 6. Khóa tài khoản có nhập lý do
    @PostMapping("/user/lock/{id}")
    public String lockUser(
            @PathVariable("id") Integer id,
            @RequestParam(value = "reason", required = false) String reason,
            RedirectAttributes redirectAttributes) {

        try {
            userService.lockUser(id, reason);
            redirectAttributes.addFlashAttribute("message", "Đã khóa tài khoản thành công!");
            redirectAttributes.addFlashAttribute("messageType", "info");
        } catch (SecurityException se) {
            redirectAttributes.addFlashAttribute("message", se.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "danger");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "warning");
        }

        return "redirect:/admin/users";
    }

    // 7. Mở khóa tài khoản người dùng
    @GetMapping("/user/unlock/{id}")
    public String unlockUser(@PathVariable("id") Integer id, RedirectAttributes redirectAttributes) {
        try {
            userService.unlockUser(id);
            redirectAttributes.addFlashAttribute("message", "Đã mở khóa tài khoản thành công!");
            redirectAttributes.addFlashAttribute("messageType", "success");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "warning");
        }
        return "redirect:/admin/users";
    }

    // 8. Chuyển đổi trạng thái toggle
    @GetMapping({"/user/toggle/{id}"})
    public String toggleUserStatus(@PathVariable("id") Integer id, RedirectAttributes redirectAttributes) {
        try {
            boolean isActive = userService.toggleUserStatus(id);
            String action = isActive ? "Mở khóa" : "Tạm khóa";
            redirectAttributes.addFlashAttribute("message", "Đã " + action + " tài khoản thành công!");
            redirectAttributes.addFlashAttribute("messageType", "info");
        } catch (SecurityException se) {
            redirectAttributes.addFlashAttribute("message", se.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "danger");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "warning");
        }
        return "redirect:/admin/users";
    }

    // 9. Thông báo khi bấm xóa
    @GetMapping("/user/delete/{id}")
    public String deleteUser(@PathVariable("id") Integer id, RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("message", "Hệ thống đã tắt chức năng xóa tài khoản người dùng! Vui lòng sử dụng chức năng Khóa tài khoản.");
        redirectAttributes.addFlashAttribute("messageType", "warning");
        return "redirect:/admin/users";
    }
}
