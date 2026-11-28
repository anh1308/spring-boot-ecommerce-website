package com.fpoly.java5.controllers;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.fpoly.java5.entities.CategoryEntity;
import com.fpoly.java5.entities.ProductEntity;
import com.fpoly.java5.entities.ProductSizeEntity;
import com.fpoly.java5.services.ProductDataService;

@Controller
@RequestMapping({"/product", "/products"})
public class ProductController {

    @Autowired
    private ProductDataService productDataService;

    // Danh sách sản phẩm kèm bộ lọc danh mục, tìm kiếm từ khóa, sắp xếp giá và phân trang
    @GetMapping({"/list", ""})
    public String list(
            @RequestParam(value = "category", required = false) Integer categoryId,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "sort", required = false, defaultValue = "default") String sort,
            @RequestParam(value = "page", required = false, defaultValue = "0") int page,
            Model model) {

        int pageSize = 9; // 9 sản phẩm mỗi trang (lưới 3x3)
        Page<ProductEntity> productPage = productDataService.searchPaged(keyword, categoryId, sort, page, pageSize);
        CategoryEntity currentCategory = productDataService.getCategoryById(categoryId);

        model.addAttribute("products", productPage.getContent());
        model.addAttribute("productPage", productPage);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", productPage.getTotalPages());
        model.addAttribute("selectedCategoryId", categoryId);
        model.addAttribute("currentCategory", currentCategory);
        model.addAttribute("keyword", keyword);
        model.addAttribute("sort", sort);
        model.addAttribute("totalCount", productPage.getTotalElements());

        return "product/list";
    }

    // Xem trang chi tiết sản phẩm
    @GetMapping("/detail/{id}")
    public String detail(@PathVariable("id") Integer id, Model model) {
        ProductEntity product = productDataService.getById(id);
        if (product == null) {
            return "redirect:/product/list";
        }

        // Lấy 4 sản phẩm liên quan từ Service
        List<ProductEntity> related = productDataService.getTop4RelatedProducts(product.getCategoryId(), product.getProductId());

        // Lấy tồn kho theo từng size từ Service
        Map<String, Integer> sizeStockMap = new HashMap<>();
        List<ProductSizeEntity> productSizes = productDataService.getProductSizes(product);
        for (ProductSizeEntity ps : productSizes) {
            sizeStockMap.put(ps.getSizeName().toUpperCase(), ps.getQuantity());
        }

        model.addAttribute("product", product);
        model.addAttribute("relatedProducts", related);
        model.addAttribute("sizeStockMap", sizeStockMap);
        model.addAttribute("productSizes", productSizes);

        return "product/detail";
    }

    // API lấy nhanh thông tin kích cỡ và tồn kho phục vụ popup Chọn Size khi bấm "Thêm vào giỏ"
    @GetMapping("/api/{id}/sizes")
    @ResponseBody
    public ResponseEntity<?> getProductQuickSizes(@PathVariable("id") Integer id) {
        ProductEntity product = productDataService.getById(id);
        if (product == null) {
            return ResponseEntity.notFound().build();
        }

        List<ProductSizeEntity> sizes = productDataService.getProductSizes(product);
        List<Map<String, Object>> sizeList = sizes.stream().map(s -> {
            Map<String, Object> map = new HashMap<>();
            map.put("name", s.getSizeName());
            map.put("stock", s.getQuantity());
            return map;
        }).collect(Collectors.toList());

        // Nếu sản phẩm chưa cài đặt size chi tiết, tạo size mặc định
        if (sizeList.isEmpty()) {
            int q = product.getQuantity() != null ? product.getQuantity() : 0;
            sizeList = List.of("S", "M", "L", "XL", "2XL").stream().map(sName -> {
                Map<String, Object> map = new HashMap<>();
                map.put("name", sName);
                map.put("stock", q);
                return map;
            }).collect(Collectors.toList());
        }

        Map<String, Object> result = new HashMap<>();
        result.put("id", product.getProductId());
        result.put("name", product.getProductName());
        result.put("price", product.getPrice());
        result.put("image", product.getImage());
        result.put("totalStock", product.getQuantity() != null ? product.getQuantity() : 0);
        result.put("sizes", sizeList);

        return ResponseEntity.ok(result);
    }
}
