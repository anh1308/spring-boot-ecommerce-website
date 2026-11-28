package com.fpoly.java5.beans;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CategoryFormBean {

    private Integer id;

    @NotBlank(message = "Tên danh mục không được bỏ trống")
    @Size(min = 2, max = 100, message = "Tên danh mục phải từ 2 đến 100 ký tự")
    private String name;

    @NotNull(message = "Vui lòng chọn trạng thái hoạt động")
    private Boolean isActive = true;
}
