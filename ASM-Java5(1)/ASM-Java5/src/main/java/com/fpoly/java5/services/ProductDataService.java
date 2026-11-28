package com.fpoly.java5.services;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fpoly.java5.entities.CategoryEntity;
import com.fpoly.java5.entities.ProductEntity;
import com.fpoly.java5.entities.ProductSizeEntity;
import com.fpoly.java5.jpas.CategoryJPA;
import com.fpoly.java5.jpas.ProductJPA;
import com.fpoly.java5.jpas.ProductSizeJPA;

@Service
public class ProductDataService {

    @Autowired
    private ProductJPA productRepository;

    @Autowired
    private ProductSizeJPA productSizeRepository;

    @Autowired
    private CategoryJPA categoryRepository;

    public List<CategoryEntity> getCategories() {
        return categoryRepository.findByIsActiveTrue();
    }

    public List<CategoryEntity> getAllCategories() {
        return categoryRepository.findAllByOrderByCategoryIdDesc();
    }

    public CategoryEntity getCategoryById(Integer id) {
        if (id == null) return null;
        return categoryRepository.findById(id).orElse(null);
    }

    public void saveCategory(CategoryEntity category) {
        categoryRepository.save(category);
    }

    public void deleteCategory(Integer id) {
        CategoryEntity c = getCategoryById(id);
        if (c != null) {
            c.setIsActive(false);
            categoryRepository.save(c);
        }
    }

    public void deleteCategoryPermanently(Integer id) {
        if (id != null) {
            categoryRepository.deleteById(id);
        }
    }

    public long countProductsByCategoryId(Integer categoryId) {
        if (categoryId == null) return 0;
        return productRepository.countByCategoryCategoryId(categoryId);
    }

    public List<ProductEntity> getAll() {
        return productRepository.findByIsActiveTrueOrderByProductIdDesc();
    }

    public List<ProductEntity> getAllForAdmin() {
        return productRepository.findAllByOrderByProductIdDesc();
    }

    public List<ProductEntity> searchAdmin(String keyword, Integer categoryId) {
        List<ProductEntity> allProducts = productRepository.findAllByOrderByProductIdDesc();
        final String rawKw = (keyword != null && !keyword.trim().isEmpty()) ? keyword.trim().toLowerCase() : null;
        final String cleanKw = (rawKw != null) ? removeAccents(rawKw) : null;
        final Integer filterCat = (categoryId != null && categoryId > 0) ? categoryId : null;

        return allProducts.stream()
            .filter(p -> {
                if (filterCat != null) {
                    if (p.getCategory() == null || !filterCat.equals(p.getCategory().getCategoryId())) {
                        return false;
                    }
                }
                if (rawKw == null) {
                    return true;
                }
                String nameRaw = p.getProductName() != null ? p.getProductName().toLowerCase() : "";
                String nameClean = removeAccents(nameRaw);
                boolean matchName = nameRaw.contains(rawKw) || nameClean.contains(cleanKw);

                String catRaw = (p.getCategory() != null && p.getCategory().getCategoryName() != null)
                        ? p.getCategory().getCategoryName().toLowerCase() : "";
                String catClean = removeAccents(catRaw);
                boolean matchCat = catRaw.contains(rawKw) || catClean.contains(cleanKw);

                return matchName || matchCat;
            })
            .collect(Collectors.toList());
    }

    public ProductEntity getById(Integer id) {
        if (id == null) return null;
        return productRepository.findById(id).orElse(null);
    }

    public List<ProductEntity> search(String keyword, Integer categoryId, String sort) {
        Page<ProductEntity> p = searchPaged(keyword, categoryId, sort, 0, 1000);
        return p.getContent();
    }

    // Tìm kiếm đa năng theo cả TÊN SẢN PHẨM và TÊN DANH MỤC (hỗ trợ cả tiếng Việt có dấu và không dấu)
    public Page<ProductEntity> searchPaged(String keyword, Integer categoryId, String sort, int pageNum, int pageSize) {
        List<ProductEntity> allProducts = productRepository.findByIsActiveTrueOrderByProductIdDesc();

        final String rawKw = (keyword != null && !keyword.trim().isEmpty()) ? keyword.trim().toLowerCase() : null;
        final String cleanKw = (rawKw != null) ? removeAccents(rawKw) : null;
        final Integer filterCat = (categoryId != null && categoryId > 0) ? categoryId : null;

        // Lọc thông minh: khớp TÊN SẢN PHẨM HOẶC khớp TÊN DANH MỤC CỦA SẢN PHẨM
        List<ProductEntity> filtered = allProducts.stream()
            .filter(p -> {
                // 1. Nếu người dùng chọn lọc theo 1 danh mục cụ thể ở sidebar
                if (filterCat != null) {
                    if (p.getCategory() == null || !filterCat.equals(p.getCategory().getCategoryId())) {
                        return false;
                    }
                }

                // Nếu không nhập từ khóa tìm kiếm -> thỏa mãn tất cả
                if (rawKw == null) {
                    return true;
                }

                // 2. Khớp TÊN SẢN PHẨM (có dấu hoặc không dấu)
                String nameRaw = p.getProductName() != null ? p.getProductName().toLowerCase() : "";
                String nameClean = removeAccents(nameRaw);
                boolean matchName = nameRaw.contains(rawKw) || nameClean.contains(cleanKw);

                // 3. Khớp TÊN DANH MỤC CỦA SẢN PHẨM (có dấu hoặc không dấu)
                // Ví dụ: người dùng nhập "quần" -> khớp danh mục "Quần Tây / Âu" -> hiển thị toàn bộ sản phẩm thuộc danh mục Quần
                String catRaw = (p.getCategory() != null && p.getCategory().getCategoryName() != null)
                        ? p.getCategory().getCategoryName().toLowerCase() : "";
                String catClean = removeAccents(catRaw);
                boolean matchCat = catRaw.contains(rawKw) || catClean.contains(cleanKw);

                return matchName || matchCat;
            })
            .collect(Collectors.toList());

        // Sắp xếp kết quả
        if ("price-asc".equalsIgnoreCase(sort)) {
            filtered.sort(Comparator.comparing(p -> p.getPrice() != null ? p.getPrice() : 0.0));
        } else if ("price-desc".equalsIgnoreCase(sort)) {
            filtered.sort((p1, p2) -> {
                Double pr1 = p1.getPrice() != null ? p1.getPrice() : 0.0;
                Double pr2 = p2.getPrice() != null ? p2.getPrice() : 0.0;
                return pr2.compareTo(pr1);
            });
        } else {
            // Mặc định: sản phẩm mới nhất
            filtered.sort((p1, p2) -> {
                Integer id1 = p1.getProductId() != null ? p1.getProductId() : 0;
                Integer id2 = p2.getProductId() != null ? p2.getProductId() : 0;
                return id2.compareTo(id1);
            });
        }

        // Phân trang
        int total = filtered.size();
        int fromIndex = Math.min(pageNum * pageSize, total);
        int toIndex = Math.min(fromIndex + pageSize, total);
        List<ProductEntity> pagedList = filtered.subList(fromIndex, toIndex);

        Pageable pageable = PageRequest.of(pageNum, pageSize);
        return new PageImpl<>(pagedList, pageable, total);
    }

    private List<Integer> findMatchingCategoryIds(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return List.of(-1);
        }
        String cleanKeyword = removeAccents(keyword.trim().toLowerCase());
        List<CategoryEntity> allCats = categoryRepository.findAll();
        List<Integer> matched = new java.util.ArrayList<>();
        for (CategoryEntity c : allCats) {
            if (c.getCategoryName() != null) {
                String catClean = removeAccents(c.getCategoryName().toLowerCase());
                if (catClean.contains(cleanKeyword) || c.getCategoryName().toLowerCase().contains(keyword.trim().toLowerCase())) {
                    matched.add(c.getCategoryId());
                }
            }
        }
        if (matched.isEmpty()) {
            return List.of(-1); // ID không tồn tại để không gây lỗi cú pháp IN trong SQL
        }
        return matched;
    }

    private static String removeAccents(String text) {
        if (text == null) return "";
        String normalized = java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFD);
        return java.util.regex.Pattern.compile("\\p{InCombiningDiacriticalMarks}+")
                .matcher(normalized)
                .replaceAll("")
                .replace('đ', 'd')
                .replace('Đ', 'D')
                .toLowerCase();
    }

    public ProductEntity save(ProductEntity p) {
        return productRepository.save(p);
    }

    public void delete(Integer id) {
        ProductEntity p = getById(id);
        if (p != null) {
            p.setIsActive(false); // Xóa mềm để bảo toàn lịch sử đơn hàng
            productRepository.save(p);
        }
    }

    public List<ProductSizeEntity> getProductSizes(ProductEntity product) {
        if (product == null) return List.of();
        return productSizeRepository.findByProduct(product);
    }

    public int getSizeStock(Integer productId, String size) {
        if (productId == null) return 0;
        if (size != null && !size.isBlank()) {
            return productSizeRepository.findByProductProductIdAndSizeName(productId, size.trim())
                    .map(ProductSizeEntity::getQuantity)
                    .orElseGet(() -> {
                        ProductEntity p = getById(productId);
                        return p != null && p.getQuantity() != null ? p.getQuantity() : 0;
                    });
        }
        ProductEntity p = getById(productId);
        return p != null && p.getQuantity() != null ? p.getQuantity() : 0;
    }

    @Transactional
    public void saveProductSizes(ProductEntity product, Integer sizeS, Integer sizeM, Integer sizeL, Integer sizeXL, Integer size2XL) {
        if (product == null) return;

        Map<String, Integer> sizeMap = new LinkedHashMap<>();
        sizeMap.put("S", sizeS != null ? sizeS : 0);
        sizeMap.put("M", sizeM != null ? sizeM : 0);
        sizeMap.put("L", sizeL != null ? sizeL : 0);
        sizeMap.put("XL", sizeXL != null ? sizeXL : 0);
        sizeMap.put("2XL", size2XL != null ? size2XL : 0);

        List<ProductSizeEntity> currentSizes = productSizeRepository.findByProduct(product);
        Map<String, ProductSizeEntity> currentMap = currentSizes.stream()
                .collect(Collectors.toMap(s -> s.getSizeName().toUpperCase(), s -> s, (s1, s2) -> s1));

        for (Map.Entry<String, Integer> entry : sizeMap.entrySet()) {
            ProductSizeEntity pse = currentMap.get(entry.getKey());
            if (pse != null) {
                pse.setQuantity(entry.getValue());
                productSizeRepository.save(pse);
            } else {
                productSizeRepository.save(new ProductSizeEntity(product, entry.getKey(), entry.getValue()));
            }
        }
    }

    public List<ProductEntity> getTop4RelatedProducts(Integer categoryId, Integer productId) {
        return productRepository.findTop4ByIsActiveTrueAndCategoryCategoryIdAndProductIdNot(categoryId, productId);
    }

    public long countActiveProducts() {
        return productRepository.countByIsActiveTrue();
    }

    public List<ProductEntity> getRecentProducts() {
        List<ProductEntity> recentProducts = productRepository.findTop5ByOrderByCreatedAtDesc();
        if (recentProducts.isEmpty()) {
            recentProducts = productRepository.findTop8ByIsActiveTrueOrderByProductIdDesc();
        }
        return recentProducts;
    }
}
