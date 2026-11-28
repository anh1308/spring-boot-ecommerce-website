package com.fpoly.java5.controllers;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.fpoly.java5.entities.ProductEntity;
import com.fpoly.java5.services.ProductDataService;

@Controller
public class HomeController {

    @Autowired
    private ProductDataService productDataService;

    @GetMapping({"/", "/home", "/index"})
    public String index(Model model) {
        List<ProductEntity> all = productDataService.getAll();

        // Sản phẩm mới nhất (4 sản phẩm đầu)
        List<ProductEntity> newProducts = all.stream().limit(4).collect(Collectors.toList());

        // Sản phẩm bán chạy (các sản phẩm tiếp theo)
        List<ProductEntity> bestSellers = all.stream().skip(4).limit(4).collect(Collectors.toList());
        if (bestSellers.isEmpty()) {
            bestSellers = newProducts;
        }

        model.addAttribute("newProducts", newProducts);
        model.addAttribute("bestSellers", bestSellers);
        model.addAttribute("categories", productDataService.getCategories());

        return "index";
    }
}