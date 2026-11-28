package com.fpoly.java5.controllers;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.fpoly.java5.entities.CategoryEntity;
import com.fpoly.java5.entities.UserEntity;
import com.fpoly.java5.services.CartService;
import com.fpoly.java5.services.CookieService;
import com.fpoly.java5.services.ProductDataService;
import com.fpoly.java5.services.UserService;

import jakarta.servlet.http.HttpSession;

@ControllerAdvice
public class GlobalControllerAdvice {

    @Autowired
    private CartService cartService;

    @Autowired
    private ProductDataService productDataService;

    @Autowired
    private CookieService cookieService;

    @Autowired
    private UserService userService;

    @ModelAttribute("cartCount")
    public int getCartCount() {
        return cartService.getCount();
    }

    @ModelAttribute("categories")
    public List<CategoryEntity> getGlobalCategories() {
        return productDataService.getCategories();
    }

    /**
     * Tự động phục hồi phiên làm việc từ Cookie nếu Session bị trống và kiểm tra trạng thái hoạt động thực tế
     */
    private UserEntity restoreUserFromCookie(HttpSession session) {
        UserEntity user = (UserEntity) session.getAttribute("userObj");
        if (user != null) {
            Optional<UserEntity> freshOpt = userService.getUserById(user.getUserId());
            if (freshOpt.isEmpty() || !Boolean.TRUE.equals(freshOpt.get().getIsActive())) {
                session.removeAttribute("userObj");
                session.removeAttribute("currentUser");
                session.removeAttribute("userRole");
                session.removeAttribute("CHECKOUT_ITEMS");
                cookieService.remove("user_email");
                cookieService.remove("user_role");
                return null;
            }
            return freshOpt.get();
        }

        String cookieEmail = cookieService.getValue("user_email");
        if (cookieEmail != null && !cookieEmail.isBlank()) {
            Optional<UserEntity> userOpt = userService.getUserByEmail(cookieEmail.trim());
            if (userOpt.isPresent() && Boolean.TRUE.equals(userOpt.get().getIsActive())) {
                user = userOpt.get();
                session.setAttribute("userObj", user);
                session.setAttribute("currentUser", user.getFullName());
                session.setAttribute("userRole", user.getRole());
                return user;
            } else {
                cookieService.remove("user_email");
                cookieService.remove("user_role");
            }
        }
        return null;
    }

    @ModelAttribute("currentUser")
    public Object getCurrentUser(HttpSession session) {
        UserEntity user = restoreUserFromCookie(session);
        return user != null ? user.getFullName() : null;
    }

    @ModelAttribute("userObj")
    public Object getUserObj(HttpSession session) {
        return restoreUserFromCookie(session);
    }

    @ModelAttribute("userRole")
    public Object getUserRole(HttpSession session) {
        UserEntity user = restoreUserFromCookie(session);
        return user != null ? user.getRole() : null;
    }
}
