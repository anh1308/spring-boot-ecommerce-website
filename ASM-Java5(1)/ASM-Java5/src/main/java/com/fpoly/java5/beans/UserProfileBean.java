package com.fpoly.java5.beans;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileBean {

    private Integer id;

    @NotBlank(message = "Họ và tên không được bỏ trống")
    private String fullName;

    private String email;

    @NotBlank(message = "Số điện thoại không được bỏ trống")
    @Pattern(regexp = "^(0[3|5|7|8|9])[0-9]{8}$", message = "Số điện thoại phải gồm 10 chữ số (bắt đầu bằng 03, 05, 07, 08, 09)")
    private String phone;

    @NotBlank(message = "Địa chỉ không được bỏ trống")
    private String address;

    private String oldPassword;
    private String newPassword;
    private String confirmPassword;

    public boolean isChangingPassword() {
        return (oldPassword != null && !oldPassword.trim().isEmpty())
                || (newPassword != null && !newPassword.trim().isEmpty())
                || (confirmPassword != null && !confirmPassword.trim().isEmpty());
    }

    public String getPasswordValidationError(String currentPasswordHash) {
        if (!isChangingPassword()) {
            return "";
        }

        if (oldPassword == null || oldPassword.trim().isEmpty()) {
            return "Vui lòng nhập mật khẩu cũ để đổi mật khẩu";
        }

        if (currentPasswordHash != null && !currentPasswordHash.equals(oldPassword.trim())) {
            return "Mật khẩu cũ không chính xác";
        }

        if (newPassword == null || newPassword.trim().isEmpty()) {
            return "Vui lòng nhập mật khẩu mới";
        }

        if (newPassword.trim().length() < 6) {
            return "Mật khẩu mới phải có tối thiểu 6 ký tự";
        }

        if (newPassword.equals(oldPassword)) {
            return "Mật khẩu mới không được trùng với mật khẩu cũ";
        }

        if (confirmPassword == null || !newPassword.equals(confirmPassword)) {
            return "Xác nhận mật khẩu mới không trùng khớp";
        }

        return "";
    }
}
