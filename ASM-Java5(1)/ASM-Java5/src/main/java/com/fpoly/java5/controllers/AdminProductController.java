package com.fpoly.java5.controllers;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.Errors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.fpoly.java5.beans.ProductFormBean;
import com.fpoly.java5.entities.CategoryEntity;
import com.fpoly.java5.entities.ProductEntity;
import com.fpoly.java5.entities.ProductSizeEntity;
import com.fpoly.java5.services.ImageUploadServices;
import com.fpoly.java5.services.OrderService;
import com.fpoly.java5.services.ProductDataService;
import com.fpoly.java5.services.UserService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/admin")
public class AdminProductController {

    @Autowired
    private ProductDataService productDataService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private UserService userService;

    @Autowired
    private ImageUploadServices imageUploadServices;

    // Trang Dashboard quản trị với số liệu thống kê qua Service
    @GetMapping({"", "/dashboard"})
    public String dashboard(Model model) {
        long totalOrders = orderService.countTotalOrders();
        double totalRevenue = orderService.getDeliveredRevenue();
        long totalProducts = productDataService.countActiveProducts();
        long totalUsers = userService.countTotalUsers();
        List<ProductEntity> recentProducts = productDataService.getRecentProducts();

        model.addAttribute("totalOrders", totalOrders);
        model.addAttribute("totalRevenue", totalRevenue);
        model.addAttribute("totalProducts", totalProducts);
        model.addAttribute("totalUsers", totalUsers);
        model.addAttribute("recentProducts", recentProducts);

        return "admin/dashboard";
    }

    // Danh sách sản phẩm kèm tìm kiếm và lọc danh mục
    @GetMapping("/products")
    public String productList(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "category", required = false) Integer categoryId,
            Model model) {

        List<ProductEntity> products = productDataService.searchAdmin(keyword, categoryId);

        model.addAttribute("products", products);
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedCategory", categoryId);
        return "admin/product/list";
    }

    // Form thêm sản phẩm
    @GetMapping({"/products/create", "/product/form", "/product-form"})
    public String createProductForm(Model model) {
        model.addAttribute("bean", new ProductFormBean());
        model.addAttribute("isEdit", false);
        return "admin/product/form";
    }

    // Form sửa sản phẩm
    @GetMapping("/products/edit/{id}")
    public String editProductForm(@PathVariable("id") Integer id, Model model, RedirectAttributes redirectAttributes) {
        ProductEntity p = productDataService.getById(id);
        if (p == null) {
            redirectAttributes.addFlashAttribute("errorMsg", "Không tìm thấy sản phẩm có mã #" + id);
            return "redirect:/admin/products";
        }

        ProductFormBean bean = new ProductFormBean();
        bean.setName(p.getProductName());
        bean.setPrice(p.getPrice() != null ? p.getPrice().intValue() : 0);
        bean.setQuantity(p.getQuantity() != null ? p.getQuantity() : 0);
        bean.setCategory(p.getCategory() != null ? p.getCategory().getCategoryId() : null);
        bean.setDesc(p.getDescription() != null ? p.getDescription() : "");
        bean.setStatus(Boolean.TRUE.equals(p.getIsActive()) ? 1 : 2);

        // Nạp số lượng tồn kho theo từng size từ Service
        List<ProductSizeEntity> sizes = productDataService.getProductSizes(p);
        for (ProductSizeEntity s : sizes) {
            if ("S".equalsIgnoreCase(s.getSizeName())) bean.setSizeS(s.getQuantity());
            else if ("M".equalsIgnoreCase(s.getSizeName())) bean.setSizeM(s.getQuantity());
            else if ("L".equalsIgnoreCase(s.getSizeName())) bean.setSizeL(s.getQuantity());
            else if ("XL".equalsIgnoreCase(s.getSizeName())) bean.setSizeXL(s.getQuantity());
            else if ("2XL".equalsIgnoreCase(s.getSizeName())) bean.setSize2XL(s.getQuantity());
        }

        model.addAttribute("bean", bean);
        model.addAttribute("productId", id);
        model.addAttribute("currentImage", p.getImage());
        model.addAttribute("isEdit", true);

        return "admin/product/form";
    }

    // Xử lý Form thêm mới sản phẩm
    @PostMapping({"/products/create", "/product/form", "/product-form"})
    public String handleSaveProduct(
            Model model,
            @Valid @ModelAttribute("bean") ProductFormBean bean,
            Errors errors,
            RedirectAttributes redirectAttributes) {

        String imageError = bean.getImageError(false);

        if (!errors.hasErrors() && imageError.isEmpty()) {
            String uploadedFileName = null;
            if (bean.getImages() != null) {
                for (MultipartFile file : bean.getImages()) {
                    if (file != null && !file.isEmpty()) {
                        try {
                            String imgName = imageUploadServices.save(file);
                            if (uploadedFileName == null) {
                                uploadedFileName = "/uploads/" + imgName;
                            }
                        } catch (Exception e) {
                            System.out.println("Lỗi lưu ảnh: " + e.getMessage());
                        }
                    }
                }
            }

            String imgUrl = (uploadedFileName != null) ? uploadedFileName : "https://images.unsplash.com/photo-1523381210434-271e8be1f52b?w=600";
            CategoryEntity category = productDataService.getCategoryById(bean.getCategory());
            
            ProductEntity newProduct = new ProductEntity();
            newProduct.setProductName(bean.getName());
            newProduct.setCategory(category);
            newProduct.setPrice(bean.getPrice() != null ? bean.getPrice().doubleValue() : 0.0);
            int totalQty = bean.calculateTotalQuantity();
            newProduct.setQuantity(totalQty);
            newProduct.setDescription(bean.getDesc());
            newProduct.setImageUrl(imgUrl);
            newProduct.setIsActive(bean.getStatus() != null && bean.getStatus() == 1);

            ProductEntity savedProduct = productDataService.save(newProduct);
            productDataService.saveProductSizes(savedProduct, bean.getSizeS(), bean.getSizeM(), bean.getSizeL(), bean.getSizeXL(), bean.getSize2XL());

            redirectAttributes.addFlashAttribute("successMsg", "Thêm sản phẩm thành công!");
            return "redirect:/admin/products";
        }

        model.addAttribute("isEdit", false);
        return "admin/product/form";
    }

    // Xử lý Form sửa sản phẩm
    @PostMapping("/products/edit/{id}")
    public String handleUpdateProduct(
            @PathVariable("id") Integer id,
            Model model,
            @Valid @ModelAttribute("bean") ProductFormBean bean,
            Errors errors,
            RedirectAttributes redirectAttributes) {

        ProductEntity existing = productDataService.getById(id);
        if (existing == null) {
            redirectAttributes.addFlashAttribute("errorMsg", "Không tìm thấy sản phẩm cần sửa!");
            return "redirect:/admin/products";
        }

        String imageError = bean.getImageError(true);

        if (!errors.hasErrors() && imageError.isEmpty()) {
            String uploadedFileName = null;
            if (bean.getImages() != null) {
                for (MultipartFile file : bean.getImages()) {
                    if (file != null && !file.isEmpty()) {
                        try {
                            String imgName = imageUploadServices.save(file);
                            if (uploadedFileName == null) {
                                uploadedFileName = "/uploads/" + imgName;
                            }
                        } catch (Exception e) {
                            System.out.println("Lỗi cập nhật ảnh: " + e.getMessage());
                        }
                    }
                }
            }

            CategoryEntity category = productDataService.getCategoryById(bean.getCategory());
            existing.setProductName(bean.getName());
            existing.setCategory(category);
            existing.setPrice(bean.getPrice() != null ? bean.getPrice().doubleValue() : 0.0);
            int totalQty = bean.calculateTotalQuantity();
            existing.setQuantity(totalQty);
            existing.setDescription(bean.getDesc());
            existing.setIsActive(bean.getStatus() != null && bean.getStatus() == 1);
            if (uploadedFileName != null) {
                existing.setImageUrl(uploadedFileName);
            }

            ProductEntity updatedProduct = productDataService.save(existing);
            productDataService.saveProductSizes(updatedProduct, bean.getSizeS(), bean.getSizeM(), bean.getSizeL(), bean.getSizeXL(), bean.getSize2XL());

            redirectAttributes.addFlashAttribute("successMsg", "Cập nhật sản phẩm #" + id + " thành công!");
            return "redirect:/admin/products";
        }

        model.addAttribute("productId", id);
        model.addAttribute("currentImage", existing.getImage());
        model.addAttribute("isEdit", true);
        return "admin/product/form";
    }

    // Xóa sản phẩm
    @GetMapping("/products/delete/{id}")
    public String deleteProduct(@PathVariable("id") Integer id, RedirectAttributes redirectAttributes) {
        productDataService.delete(id);
        redirectAttributes.addFlashAttribute("successMsg", "Đã xóa sản phẩm thành công!");
        return "redirect:/admin/products";
    }

    @ModelAttribute("categories")
    public List<CategoryEntity> getCategoryEntities() {
        return productDataService.getCategories();
    }
}
