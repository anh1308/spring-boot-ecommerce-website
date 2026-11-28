package com.fpoly.java5.services;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Service
public class CookieService {

    @Autowired
    private HttpServletRequest request;

    @Autowired
    private HttpServletResponse response;

    /**
     * Đọc cookie từ request theo tên
     * @param name Tên cookie cần tìm
     * @return Cookie hoặc null nếu không tồn tại
     */
    public Cookie get(String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if (cookie.getName().equalsIgnoreCase(name)) {
                    return cookie;
                }
            }
        }
        return null;
    }

    /**
     * Lấy giá trị chuỗi của cookie theo tên
     * @param name Tên cookie
     * @return Giá trị chuỗi đã giải mã hoặc chuỗi rỗng nếu không tìm thấy
     */
    public String getValue(String name) {
        Cookie cookie = get(name);
        if (cookie != null && cookie.getValue() != null) {
            try {
                return URLDecoder.decode(cookie.getValue(), StandardCharsets.UTF_8);
            } catch (Exception e) {
                return cookie.getValue();
            }
        }
        return "";
    }

    /**
     * Tạo và gửi cookie về client
     * @param name Tên cookie
     * @param value Giá trị cookie
     * @param hours Thời gian sống tính theo giờ (<= 0 sẽ bị xóa)
     * @return Đối tượng Cookie đã thêm
     */
    public Cookie add(String name, String value, int hours) {
        String encodedValue = "";
        if (value != null) {
            try {
                encodedValue = URLEncoder.encode(value, StandardCharsets.UTF_8);
            } catch (Exception e) {
                encodedValue = value;
            }
        }
        Cookie cookie = new Cookie(name, encodedValue);
        cookie.setMaxAge(hours * 3600);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        response.addCookie(cookie);
        return cookie;
    }

    /**
     * Xóa cookie khỏi client
     * @param name Tên cookie cần xóa
     */
    public void remove(String name) {
        Cookie cookie = new Cookie(name, "");
        cookie.setMaxAge(0);
        cookie.setPath("/");
        response.addCookie(cookie);
    }
}
