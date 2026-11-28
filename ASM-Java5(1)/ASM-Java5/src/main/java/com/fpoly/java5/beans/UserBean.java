package com.fpoly.java5.beans;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserBean {
    
    private Integer id;

    @NotBlank(message = "Họ và tên không được bỏ trống")
    private String fullName;

    @NotBlank(message = "Email không được bỏ trống")
    @Pattern(regexp = "^[a-zA-Z0-9._%+-]+@gmail\\.com$", message = "Email phải đúng định dạng @gmail.com (ví dụ: example@gmail.com)")
    private String email;

    private String password;

    @NotBlank(message = "Số điện thoại không được bỏ trống")
    @Pattern(regexp = "^(0[3|5|7|8|9])[0-9]{8}$", message = "Số điện thoại phải gồm 10 chữ số (bắt đầu bằng 03, 05, 07, 08, 09)")
    private String phone;

    @NotBlank(message = "Địa chỉ không được bỏ trống")
    private String address;

    @NotNull(message = "Vui lòng chọn vai trò")
    private Integer role = 0;       // 0: Khách hàng (User)

    @NotNull(message = "Vui lòng chọn trạng thái")
    private Boolean isActive = true; // 1: Hoạt động, 0: Tạm khóa

    private String lockReason;

    private String createdAt;

    public String getPasswordError(boolean isEdit) {
        if (!isEdit && (password == null || password.trim().isEmpty())) {
            return "Mật khẩu không được bỏ trống";
        }
        if (password != null && !password.trim().isEmpty() && !"******".equals(password)) {
            if (password.length() < 6) {
                return "Mật khẩu phải từ 6 ký tự trở lên";
            }
        }
        return "";
    }
}