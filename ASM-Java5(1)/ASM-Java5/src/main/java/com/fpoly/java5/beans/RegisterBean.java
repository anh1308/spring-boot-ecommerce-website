package com.fpoly.java5.beans;

import org.hibernate.validator.constraints.Length;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RegisterBean {

    @NotBlank(message = "Họ và tên không được bỏ trống")
    private String fullname;

    @NotBlank(message = "Email không được bỏ trống")
    @Pattern(regexp = "^[a-zA-Z0-9._%+-]+@gmail\\.com$", message = "Email phải đúng định dạng @gmail.com (ví dụ: example@gmail.com)")
    private String email;

    @NotBlank(message = "Số điện thoại không được bỏ trống")
    @Pattern(regexp = "^(0[3|5|7|8|9])[0-9]{8}$", message = "Số điện thoại phải gồm 10 chữ số (bắt đầu bằng 03, 05, 07, 08, 09)")
    private String phone;

    @NotBlank(message = "Địa chỉ không được bỏ trống")
    private String address;

    @NotBlank(message = "Mật khẩu không được bỏ trống")
    @Length(min = 6, message = "Mật khẩu phải từ 6 ký tự trở lên")
    private String password;

    @NotBlank(message = "Vui lòng xác nhận mật khẩu")
    private String confirmPassword;

    public String getConfirmPasswordError() {
        if (confirmPassword != null && password != null && !confirmPassword.equals(password)) {
            return "Mật khẩu xác nhận không trùng khớp";
        }
        return "";
    }
}
