package com.fpoly.java5.beans;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginBean {

    @NotBlank(message = "Tài khoản hoặc Email không được bỏ trống")
    private String email;

    @NotBlank(message = "Mật khẩu không được bỏ trống")
    private String password;

    private boolean remember = true; // Mặc định ghi nhớ đăng nhập qua Cookie
}
