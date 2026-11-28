package com.fpoly.java5.beans;

import java.util.List;

import org.hibernate.validator.constraints.Length;
import org.hibernate.validator.constraints.Range;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductFormBean {

    @NotBlank(message = "Tên sản phẩm không được bỏ trống")
    private String name;

    @NotBlank(message = "Mô tả không được bỏ trống")
    @Length(min = 10, message = "Mô tả tối thiểu 10 ký tự")
    private String desc;

    @NotNull(message = "Giá không được để trống")
    @Min(value = 10000, message = "Giá thấp nhất là 10.000 VNĐ")
    private Integer price;

    private Integer quantity = 0;

    // Quản lý số lượng tồn kho theo từng Size
    private Integer sizeS = 0;
    private Integer sizeM = 0;
    private Integer sizeL = 0;
    private Integer sizeXL = 0;
    private Integer size2XL = 0;

    public int calculateTotalQuantity() {
        int total = 0;
        if (sizeS != null && sizeS > 0) total += sizeS;
        if (sizeM != null && sizeM > 0) total += sizeM;
        if (sizeL != null && sizeL > 0) total += sizeL;
        if (sizeXL != null && sizeXL > 0) total += sizeXL;
        if (size2XL != null && size2XL > 0) total += size2XL;
        return total > 0 ? total : (quantity != null ? quantity : 0);
    }

    @NotNull(message = "Vui lòng chọn danh mục")
    @Min(value = 1, message = "Vui lòng chọn danh mục")
    private Integer category;

    private List<MultipartFile> images;

    @NotNull(message = "Vui lòng chọn trạng thái")
    @Range(min = 1, max = 2, message = "Vui lòng chọn trạng thái")
    private Integer status;

    public String getImageError() {
        return getImageError(false);
    }

    public String getImageError(boolean isEdit) {
        if (images == null || images.isEmpty() || images.get(0).isEmpty()) {
            if (isEdit) {
                return ""; // Khi chỉnh sửa, không bắt buộc upload ảnh mới
            }
            return "Ảnh sản phẩm là bắt buộc";
        }

        if (images.size() > 5) {
            return "Mỗi sản phẩm chỉ tải tối đa 5 ảnh";
        }

        double maxSize = 1024 * 1024 * 5; // 5MB
        for (MultipartFile file : images) {
            if (file != null && !file.isEmpty()) {
                if (file.getContentType() == null || !file.getContentType().startsWith("image/")) {
                    return "File tải lên phải là hình ảnh";
                }
                if (file.getSize() > maxSize) {
                    return "Kích thước mỗi file không vượt quá 5MB";
                }
            }
        }
        return "";
    }
}