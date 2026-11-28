package com.fpoly.java5.controllers;

import java.text.Normalizer;
import java.util.List;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.Errors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.fpoly.java5.beans.CategoryFormBean;
import com.fpoly.java5.entities.CategoryEntity;
import com.fpoly.java5.services.ProductDataService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/admin")
public class AdminCategoryController {

    private static final Pattern DIACRITICAL_MARKS = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");

    @Autowired
    private ProductDataService productDataService;

    // Chuẩn hóa tên danh mục: xóa dấu tiếng Việt, loại bỏ khoảng trắng thừa, chuyển chữ thường
    // Ví dụ: "Giày da", "giay da", "giày da", "  Giày   da  " -> "giay da"
    public static String normalizeCategoryName(String input) {
        if (input == null) {
            return "";
        }
        String trimmed = input.trim();
        if (trimmed.isEmpty()) {
            return "";
        }
        String normalized = Normalizer.normalize(trimmed, Normalizer.Form.NFD);
        String result = DIACRITICAL_MARKS.matcher(normalized).replaceAll("");
        result = result.replace('đ', 'd').replace('Đ', 'D');
        result = result.replaceAll("\\s+", " ").toLowerCase();
        return result;
    }

    // Trang danh sách danh mục
    @GetMapping({"/categories", "/category/list"})
    public String categoryList(Model model) {
        model.addAttribute("categories", productDataService.getAllCategories());
        return "admin/category/list";
    }

    // Trang Form thêm danh mục mới
    @GetMapping({"/category/create", "/category/form", "/categories/create"})
    public String createCategoryForm(Model model) {
        model.addAttribute("category", new CategoryFormBean());
        model.addAttribute("isEdit", false);
        return "admin/category/form";
    }

    // Trang Form sửa danh mục
    @GetMapping("/category/edit/{id}")
    public String editCategoryForm(@PathVariable("id") Integer id, Model model) {
        CategoryEntity category = productDataService.getCategoryById(id);
        if (category == null) {
            return "redirect:/admin/categories";
        }
        CategoryFormBean bean = new CategoryFormBean(category.getId(), category.getName(), category.getIsActive());
        model.addAttribute("category", bean);
        model.addAttribute("isEdit", true);
        return "admin/category/form";
    }

    // Xử lý Thêm danh mục với Bean Validation & kiểm tra trùng tên / khoảng trắng
    @PostMapping({"/category/create", "/categories/create"})
    public String saveCategory(
            Model model,
            @Valid @ModelAttribute("category") CategoryFormBean bean,
            Errors errors,
            RedirectAttributes redirectAttributes) {

        String normInput = normalizeCategoryName(bean.getName());
        if (normInput.isEmpty()) {
            errors.rejectValue("name", "empty", "Tên danh mục không được để trống hoặc chỉ chứa khoảng trắng");
        } else {
            List<CategoryEntity> allCategories = productDataService.getAllCategories();
            boolean isDuplicate = allCategories.stream()
                    .anyMatch(c -> normalizeCategoryName(c.getName()).equals(normInput));
            if (isDuplicate) {
                errors.rejectValue("name", "duplicate", "Tên danh mục đã tồn tại trong hệ thống (không phân biệt dấu hoặc hoa/thường)!");
            }
        }

        if (errors.hasErrors()) {
            model.addAttribute("isEdit", false);
            return "admin/category/form";
        }

        CategoryEntity category = new CategoryEntity(null, bean.getName().trim(), bean.getIsActive() != null ? bean.getIsActive() : true);
        productDataService.saveCategory(category);

        redirectAttributes.addFlashAttribute("message", "Đã thêm danh mục \"" + category.getName() + "\" thành công!");
        redirectAttributes.addFlashAttribute("messageType", "success");
        return "redirect:/admin/categories";
    }

    // Xử lý Cập nhật danh mục với Bean Validation & kiểm tra trùng tên / khoảng trắng
    @PostMapping("/category/edit/{id}")
    public String updateCategory(
            @PathVariable("id") Integer id,
            Model model,
            @Valid @ModelAttribute("category") CategoryFormBean bean,
            Errors errors,
            RedirectAttributes redirectAttributes) {

        String normInput = normalizeCategoryName(bean.getName());
        if (normInput.isEmpty()) {
            errors.rejectValue("name", "empty", "Tên danh mục không được để trống hoặc chỉ chứa khoảng trắng");
        } else {
            List<CategoryEntity> allCategories = productDataService.getAllCategories();
            boolean isDuplicate = allCategories.stream()
                    .filter(c -> !c.getId().equals(id))
                    .anyMatch(c -> normalizeCategoryName(c.getName()).equals(normInput));
            if (isDuplicate) {
                errors.rejectValue("name", "duplicate", "Tên danh mục đã tồn tại trong hệ thống (không phân biệt dấu hoặc hoa/thường)!");
            }
        }

        if (errors.hasErrors()) {
            bean.setId(id);
            model.addAttribute("isEdit", true);
            return "admin/category/form";
        }

        CategoryEntity existing = productDataService.getCategoryById(id);
        if (existing != null) {
            existing.setName(bean.getName().trim());
            existing.setIsActive(bean.getIsActive() != null ? bean.getIsActive() : true);
            productDataService.saveCategory(existing);
            redirectAttributes.addFlashAttribute("message", "Đã cập nhật danh mục #" + id + " thành công!");
            redirectAttributes.addFlashAttribute("messageType", "success");
        }
        return "redirect:/admin/categories";
    }

    // Khóa / Mở khóa trạng thái danh mục (không xóa dữ liệu)
    @GetMapping({"/category/toggle/{id}", "/category/toggle-status/{id}"})
    public String toggleCategoryStatus(@PathVariable("id") Integer id, RedirectAttributes redirectAttributes) {
        CategoryEntity existing = productDataService.getCategoryById(id);
        if (existing != null) {
            boolean newStatus = !Boolean.TRUE.equals(existing.getIsActive());
            existing.setIsActive(newStatus);
            productDataService.saveCategory(existing);
            String status = newStatus ? "mở khóa" : "khóa";
            redirectAttributes.addFlashAttribute("message", "Đã " + status + " danh mục #" + id + " (\"" + existing.getName() + "\") thành công!");
            redirectAttributes.addFlashAttribute("messageType", "info");
        }
        return "redirect:/admin/categories";
    }

    // Xóa vĩnh viễn danh mục (Kiểm tra an toàn nếu đang có sản phẩm liên kết)
    @GetMapping("/category/delete/{id}")
    public String deleteCategory(@PathVariable("id") Integer id, RedirectAttributes redirectAttributes) {
        CategoryEntity existing = productDataService.getCategoryById(id);
        if (existing == null) {
            redirectAttributes.addFlashAttribute("message", "Danh mục không tồn tại!");
            redirectAttributes.addFlashAttribute("messageType", "warning");
            return "redirect:/admin/categories";
        }

        long productCount = productDataService.countProductsByCategoryId(id);
        if (productCount > 0) {
            redirectAttributes.addFlashAttribute("message", "Không thể xóa danh mục \"" + existing.getName() + "\" vì đang có " + productCount + " sản phẩm liên kết! Vui lòng chuyển/xóa sản phẩm trước hoặc chọn nút Khóa.");
            redirectAttributes.addFlashAttribute("messageType", "danger");
            return "redirect:/admin/categories";
        }

        productDataService.deleteCategoryPermanently(id);
        redirectAttributes.addFlashAttribute("message", "Đã xóa vĩnh viễn danh mục \"" + existing.getName() + "\" thành công!");
        redirectAttributes.addFlashAttribute("messageType", "success");
        return "redirect:/admin/categories";
    }
}

