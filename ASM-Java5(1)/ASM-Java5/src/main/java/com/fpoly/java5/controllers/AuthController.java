package com.fpoly.java5.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.Errors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.fpoly.java5.beans.LoginBean;
import com.fpoly.java5.beans.RegisterBean;
import com.fpoly.java5.beans.UserProfileBean;
import com.fpoly.java5.entities.UserEntity;
import com.fpoly.java5.services.CookieService;
import com.fpoly.java5.services.MailerService;
import com.fpoly.java5.services.UserService;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

@Controller
@RequestMapping({"/account", "/auth"})
public class AuthController {

    @Autowired
    private UserService userService;

    @Autowired
    private CookieService cookieService;

    @Autowired
    private MailerService mailerService;

    // --- ĐĂNG NHẬP ---
    @GetMapping("/login")
    public String loginUI(@RequestParam(value = "registered", required = false) String registered, Model model, HttpSession session) {
        if ("true".equals(registered)) {
            model.addAttribute("successMsg", "Đăng ký thành công! Vui lòng đăng nhập.");
        }
        if (session.getAttribute("authError") != null) {
            model.addAttribute("authError", session.getAttribute("authError"));
            session.removeAttribute("authError");
        }

        LoginBean bean = new LoginBean();
        // Tự động đọc email từ Cookie (nếu vừa đăng ký hoặc đã từng ghi nhớ tài khoản)
        String savedEmail = cookieService.getValue("registered_email");
        if (savedEmail.isBlank()) {
            savedEmail = cookieService.getValue("user_email");
        }
        if (!savedEmail.isBlank()) {
            bean.setEmail(savedEmail);
        }

        model.addAttribute("bean", bean);
        return "login";
    }

    @PostMapping("/login")
    public String handleLogin(
            Model model,
            @Valid @ModelAttribute("bean") LoginBean bean,
            Errors errors,
            HttpSession session) {

        if (errors.hasErrors()) {
            return "login";
        }

        // Gọi nghiệp vụ xác thực từ UserService
        UserEntity user = userService.authenticate(bean.getEmail(), bean.getPassword());

        if (user == null) {
            session.removeAttribute("currentUser");
            session.removeAttribute("userObj");
            session.removeAttribute("userRole");
            cookieService.remove("user_email");
            cookieService.remove("user_role");
            model.addAttribute("loginError", "Tài khoản hoặc mật khẩu không chính xác!");
            return "login";
        }

        // Kiểm tra tài khoản có bị khóa không
        if (user.getIsActive() != null && !user.getIsActive()) {
            session.removeAttribute("currentUser");
            session.removeAttribute("userObj");
            session.removeAttribute("userRole");
            cookieService.remove("user_email");
            cookieService.remove("user_role");
            String reasonText = (user.getLockReason() != null && !user.getLockReason().isBlank()) 
                    ? " (Lý do: " + user.getLockReason() + ")" 
                    : "";
            model.addAttribute("loginError", "Tài khoản của bạn đã bị khóa" + reasonText + ". Vui lòng liên hệ quản trị viên!");
            return "login";
        }

        // Xử lý lưu COOKIE theo tùy chọn ghi nhớ tài khoản
        if (bean.isRemember()) {
            cookieService.add("user_email", user.getEmail(), 720);
            cookieService.add("user_role", String.valueOf(user.getRole()), 720);
        } else {
            cookieService.remove("user_email");
            cookieService.remove("user_role");
        }
        cookieService.remove("registered_email");

        // Lưu thông tin xác thực vào Session
        session.setAttribute("currentUser", user.getFullName());
        session.setAttribute("userObj", user);
        session.setAttribute("userRole", user.getRole());

        // Kiểm tra URL được lưu chuyển hướng trước đó
        String redirectUrl = (String) session.getAttribute("SECURITY_REDIRECT_URL");
        if (redirectUrl != null) {
            session.removeAttribute("SECURITY_REDIRECT_URL");
            return "redirect:" + redirectUrl;
        }

        if (user.getRole() != null && user.getRole() == 1) {
            return "redirect:/admin/dashboard";
        }

        return "redirect:/home";
    }

    // --- ĐĂNG KÝ ---
    @GetMapping("/register")
    public String registerUI(Model model) {
        model.addAttribute("bean", new RegisterBean());
        return "register";
    }

    @PostMapping("/register")
    public String handleRegister(
            Model model,
            @Valid @ModelAttribute("bean") RegisterBean bean,
            Errors errors) {

        String confirmError = bean.getConfirmPasswordError();
        if (confirmError != null && !confirmError.isEmpty()) {
            model.addAttribute("confirmError", confirmError);
        }

        if (userService.existsByEmail(bean.getEmail())) {
            model.addAttribute("emailError", "Email này đã được sử dụng. Vui lòng chọn email khác!");
            return "register";
        }

        if (!errors.hasErrors() && (confirmError == null || confirmError.isEmpty())) {
            // Gọi nghiệp vụ đăng ký từ UserService
            UserEntity newUser = userService.register(bean);

            // Lưu tài khoản vừa đăng ký vào Cookie
            cookieService.add("registered_email", newUser.getEmail(), 168);
            cookieService.add("user_email", newUser.getEmail(), 168);

            return "redirect:/account/login?registered=true";
        }

        return "register";
    }

    // --- ĐĂNG XUẤT ---
    @GetMapping("/logout")
    public String logout(HttpSession session) {
        cookieService.remove("user_email");
        cookieService.remove("user_role");
        cookieService.remove("registered_email");

        session.removeAttribute("currentUser");
        session.removeAttribute("userObj");
        session.removeAttribute("userRole");
        session.invalidate();

        return "redirect:/home";
    }

    // --- QUÊN MẬT KHẨU & XÁC THỰC OTP QUA GMAIL ---

    @GetMapping("/forgot-password")
    public String forgotPasswordUI() {
        return "forgot-password";
    }

    @PostMapping("/forgot-password")
    public String handleForgotPassword(
            @RequestParam("email") String email,
            Model model,
            HttpSession session) {

        if (email == null || email.trim().isEmpty()) {
            model.addAttribute("error", "Vui lòng nhập địa chỉ email!");
            return "forgot-password";
        }

        String cleanEmail = email.trim().toLowerCase();
        if (!cleanEmail.matches("^[a-zA-Z0-9._%+-]+@gmail\\.com$")) {
            model.addAttribute("error", "Email phải đúng định dạng @gmail.com (ví dụ: example@gmail.com)!");
            model.addAttribute("email", cleanEmail);
            return "forgot-password";
        }

        if (!userService.existsByEmail(cleanEmail)) {
            model.addAttribute("error", "Địa chỉ email này chưa được đăng ký trong hệ thống!");
            model.addAttribute("email", cleanEmail);
            return "forgot-password";
        }

        // Tạo mã OTP ngẫu nhiên 6 chữ số
        int randomOtp = (int) (Math.random() * 900000) + 100000;
        String otp = String.valueOf(randomOtp);

        // Lưu thông tin xác thực vào Session (Hiệu lực: 5 phút = 300.000 ms)
        session.setAttribute("RESET_EMAIL", cleanEmail);
        session.setAttribute("RESET_OTP", otp);
        session.setAttribute("RESET_EXPIRE", System.currentTimeMillis() + 5 * 60 * 1000);
        session.removeAttribute("OTP_VERIFIED");

        // Gửi OTP qua Gmail (có fallback in ra Console)
        mailerService.sendOtp(cleanEmail, otp);

        return "redirect:/account/verify-otp";
    }

    @GetMapping("/verify-otp")
    public String verifyOtpUI(Model model, HttpSession session) {
        String email = (String) session.getAttribute("RESET_EMAIL");
        if (email == null) {
            return "redirect:/account/forgot-password";
        }
        model.addAttribute("email", email);
        return "verify-otp";
    }

    @PostMapping("/verify-otp")
    public String handleVerifyOtp(
            @RequestParam("otp") String otpInput,
            Model model,
            HttpSession session) {

        String email = (String) session.getAttribute("RESET_EMAIL");
        String savedOtp = (String) session.getAttribute("RESET_OTP");
        Long expireTime = (Long) session.getAttribute("RESET_EXPIRE");

        if (email == null || savedOtp == null || expireTime == null) {
            return "redirect:/account/forgot-password";
        }

        model.addAttribute("email", email);

        if (System.currentTimeMillis() > expireTime) {
            model.addAttribute("error", "Mã OTP đã hết hiệu lực (quá 5 phút). Vui lòng nhấn \"Gửi lại mã OTP\"!");
            return "verify-otp";
        }

        if (otpInput == null || !otpInput.trim().equals(savedOtp)) {
            model.addAttribute("error", "Mã OTP không chính xác. Vui lòng kiểm tra lại!");
            return "verify-otp";
        }

        // Mã OTP hợp lệ
        session.setAttribute("OTP_VERIFIED", true);
        return "redirect:/account/reset-password";
    }

    @GetMapping("/resend-otp")
    public String resendOtp(Model model, HttpSession session) {
        String email = (String) session.getAttribute("RESET_EMAIL");
        if (email == null) {
            return "redirect:/account/forgot-password";
        }

        int randomOtp = (int) (Math.random() * 900000) + 100000;
        String otp = String.valueOf(randomOtp);

        session.setAttribute("RESET_OTP", otp);
        session.setAttribute("RESET_EXPIRE", System.currentTimeMillis() + 5 * 60 * 1000);
        session.removeAttribute("OTP_VERIFIED");

        mailerService.sendOtp(email, otp);

        model.addAttribute("email", email);
        model.addAttribute("successMsg", "Mã OTP mới đã được gửi lại!");
        return "verify-otp";
    }

    @GetMapping("/reset-password")
    public String resetPasswordUI(HttpSession session) {
        Boolean verified = (Boolean) session.getAttribute("OTP_VERIFIED");
        String email = (String) session.getAttribute("RESET_EMAIL");
        if (verified == null || !verified || email == null) {
            return "redirect:/account/forgot-password";
        }
        return "reset-password";
    }

    @PostMapping("/reset-password")
    public String handleResetPassword(
            @RequestParam("newPassword") String newPassword,
            @RequestParam("confirmPassword") String confirmPassword,
            Model model,
            HttpSession session) {

        Boolean verified = (Boolean) session.getAttribute("OTP_VERIFIED");
        String email = (String) session.getAttribute("RESET_EMAIL");
        if (verified == null || !verified || email == null) {
            return "redirect:/account/forgot-password";
        }

        if (newPassword == null || newPassword.trim().length() < 6) {
            model.addAttribute("error", "Mật khẩu mới phải có tối thiểu 6 ký tự!");
            return "reset-password";
        }

        if (!newPassword.equals(confirmPassword)) {
            model.addAttribute("error", "Xác nhận mật khẩu mới không trùng khớp!");
            return "reset-password";
        }

        // Cập nhật mật khẩu mới qua UserService
        userService.updatePassword(email, newPassword.trim());

        // Xóa các biến phiên OTP
        session.removeAttribute("RESET_EMAIL");
        session.removeAttribute("RESET_OTP");
        session.removeAttribute("RESET_EXPIRE");
        session.removeAttribute("OTP_VERIFIED");

        return "redirect:/account/login?resetSuccess=true";
    }

    // --- THÔNG TIN TÀI KHOẢN / CẬP NHẬT NGƯỜI DÙNG ---
    @GetMapping({"/profile", "/update-profile"})
    public String profileUI(Model model, HttpSession session) {
        UserEntity user = getLoggedInUser(session);
        if (user == null) {
            session.setAttribute("SECURITY_REDIRECT_URL", "/account/profile");
            return "redirect:/account/login";
        }

        UserProfileBean bean = new UserProfileBean();
        bean.setId(user.getUserId());
        bean.setFullName(user.getFullName());
        bean.setEmail(user.getEmail());
        bean.setPhone(user.getPhone() != null ? user.getPhone() : "");
        bean.setAddress(user.getAddress() != null ? user.getAddress() : "");

        model.addAttribute("bean", bean);
        model.addAttribute("user", user);
        return "account/profile";
    }

    @PostMapping({"/profile", "/update-profile"})
    public String handleUpdateProfile(
            Model model,
            @Valid @ModelAttribute("bean") UserProfileBean bean,
            Errors errors,
            HttpSession session) {

        UserEntity user = getLoggedInUser(session);
        if (user == null) {
            return "redirect:/account/login";
        }

        String pwdError = bean.getPasswordValidationError(user.getPasswordHash());
        if (!pwdError.isEmpty()) {
            model.addAttribute("passwordError", pwdError);
        }

        if (errors.hasErrors() || !pwdError.isEmpty()) {
            bean.setEmail(user.getEmail());
            bean.setId(user.getUserId());
            model.addAttribute("user", user);
            return "account/profile";
        }

        try {
            String newPasswordToSave = bean.isChangingPassword() ? bean.getNewPassword() : null;
            UserEntity updatedUser = userService.updateProfile(
                    user.getUserId(),
                    bean.getFullName(),
                    bean.getPhone(),
                    bean.getAddress(),
                    newPasswordToSave
            );

            // Cập nhật lại session
            session.setAttribute("userObj", updatedUser);
            session.setAttribute("currentUser", updatedUser.getFullName());

            model.addAttribute("user", updatedUser);
            model.addAttribute("successMsg", "Cập nhật thông tin tài khoản thành công!");
            // Reset các ô nhập mật khẩu
            bean.setOldPassword("");
            bean.setNewPassword("");
            bean.setConfirmPassword("");
        } catch (Exception e) {
            model.addAttribute("errorMsg", "Lỗi: " + e.getMessage());
            model.addAttribute("user", user);
        }

        return "account/profile";
    }

    private UserEntity getLoggedInUser(HttpSession session) {
        UserEntity user = (UserEntity) session.getAttribute("userObj");
        if (user == null) {
            String cookieEmail = cookieService.getValue("user_email");
            if (cookieEmail != null && !cookieEmail.isBlank()) {
                user = userService.getUserByEmail(cookieEmail.trim()).orElse(null);
            }
        }
        if (user != null) {
            user = userService.getUserById(user.getUserId()).orElse(null);
        }
        return user;
    }
}
