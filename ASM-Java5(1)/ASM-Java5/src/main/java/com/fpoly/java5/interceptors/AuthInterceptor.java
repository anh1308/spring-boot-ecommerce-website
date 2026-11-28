package com.fpoly.java5.interceptors;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.fpoly.java5.entities.UserEntity;
import com.fpoly.java5.services.CookieService;
import com.fpoly.java5.services.UserService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    @Autowired
    private CookieService cookieService;

    @Autowired
    private UserService userService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        HttpSession session = request.getSession();
        UserEntity user = (UserEntity) session.getAttribute("userObj");

        // 1. Nếu có tài khoản trong session -> luôn kiểm tra lại trạng thái thực tế từ CSDL
        if (user != null) {
            Optional<UserEntity> freshOpt = userService.getUserById(user.getUserId());
            if (freshOpt.isEmpty() || !Boolean.TRUE.equals(freshOpt.get().getIsActive())) {
                // Tài khoản đã bị Admin khóa hoặc không còn tồn tại
                String reason = freshOpt.map(UserEntity::getLockReason).orElse(null);
                String reasonMsg = "Tài khoản của bạn đã bị khóa bởi Quản trị viên"
                        + (reason != null && !reason.isBlank() ? " (Lý do: " + reason + ")" : "")
                        + "! Bạn đã được đăng xuất khỏi hệ thống.";

                // Xóa sạch phiên làm việc trong session
                session.removeAttribute("userObj");
                session.removeAttribute("currentUser");
                session.removeAttribute("userRole");
                session.removeAttribute("CHECKOUT_ITEMS");

                // Xóa sạch Cookie ghi nhớ
                cookieService.remove("user_email");
                cookieService.remove("user_role");
                cookieService.remove("registered_email");

                session.setAttribute("authError", reasonMsg);

                // Chuyển hướng ngay về trang đăng nhập, không cho ở lại trang hiện tại để đặt hàng
                response.sendRedirect("/account/login");
                return false;
            } else {
                // Đồng bộ dữ liệu mới nhất vào session
                user = freshOpt.get();
                session.setAttribute("userObj", user);
                session.setAttribute("currentUser", user.getFullName());
                session.setAttribute("userRole", user.getRole());
            }
        }

        // 2. Tự động phục hồi phiên làm việc từ Cookie nếu session chưa có
        if (user == null) {
            String cookieEmail = cookieService.getValue("user_email");
            if (cookieEmail != null && !cookieEmail.isBlank()) {
                Optional<UserEntity> userOpt = userService.getUserByEmail(cookieEmail.trim());
                if (userOpt.isPresent() && Boolean.TRUE.equals(userOpt.get().getIsActive())) {
                    user = userOpt.get();
                    session.setAttribute("userObj", user);
                    session.setAttribute("currentUser", user.getFullName());
                    session.setAttribute("userRole", user.getRole());
                } else {
                    // Cookie của tài khoản đã bị khóa -> xóa ngay
                    cookieService.remove("user_email");
                    cookieService.remove("user_role");
                }
            }
        }

        String uri = request.getRequestURI();

        // 3. Kiểm tra quyền Admin đối với các route /admin/**
        if (uri.startsWith("/admin")) {
            if (user == null) {
                session.setAttribute("SECURITY_REDIRECT_URL", uri);
                session.setAttribute("authError", "Vui lòng đăng nhập với quyền Quản trị viên để tiếp tục!");
                response.sendRedirect("/account/login");
                return false;
            }

            if (user.getRole() == null || user.getRole() != 1) {
                session.setAttribute("authError", "Tài khoản của bạn không có quyền truy cập khu vực Quản trị!");
                response.sendRedirect("/home");
                return false;
            }
        }

        // 4. Kiểm tra các trang yêu cầu bắt buộc đăng nhập (đặt hàng, thông tin tài khoản)
        if (uri.startsWith("/order") || uri.startsWith("/account/profile") || uri.startsWith("/account/orders")) {
            if (user == null) {
                session.setAttribute("SECURITY_REDIRECT_URL", uri);
                session.setAttribute("authError", "Vui lòng đăng nhập để tiếp tục!");
                response.sendRedirect("/account/login");
                return false;
            }
        }

        return true;
    }
}
