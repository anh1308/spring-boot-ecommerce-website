package com.fpoly.java5.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.fpoly.java5.entities.CategoryEntity;
import com.fpoly.java5.entities.ProductEntity;
import com.fpoly.java5.jpas.CategoryJPA;
import com.fpoly.java5.jpas.ProductJPA;

@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private CategoryJPA categoryRepository;

    @Autowired
    private ProductJPA productRepository;

    @Override
    public void run(String... args) throws Exception {
 
        if (categoryRepository.count() == 0) {
            CategoryEntity c1 = categoryRepository.save(new CategoryEntity(null, "Áo sơ mi nam", true));
            CategoryEntity c2 = categoryRepository.save(new CategoryEntity(null, "Quần Tây / Âu", true));
            CategoryEntity c3 = categoryRepository.save(new CategoryEntity(null, "Áo Khoác Outerwear", true));
            CategoryEntity c4 = categoryRepository.save(new CategoryEntity(null, "Giày Sneaker", true));
            CategoryEntity c5 = categoryRepository.save(new CategoryEntity(null, "Phụ Kiện Da", true));

            System.out.println(">> [DataInitializer] Đã tạo 5 danh mục mẫu");

            ProductEntity p1 = new ProductEntity(null, c1, "Áo Sơ Mi Oxford Slimfit Trắng", 
                "Chất liệu 100% cotton Oxford cao cấp, thoáng mát, chống nhăn, form dáng tôn dáng vẻ lịch lãm của quý ông hiện đại.", 
                380000.0, 50, "https://images.unsplash.com/photo-1596755094514-f87e34085b2c?w=600&auto=format&fit=crop&q=80", true);

            ProductEntity p2 = new ProductEntity(null, c2, "Quần Tây Xám Tro Hàn Quốc", 
                "Vải tuyết mưa co giãn nhẹ, giữ form ly thẳng tắp, đường may tỉ mỉ, phù hợp môi trường công sở lẫn dạo phố.", 
                450000.0, 40, "https://images.unsplash.com/photo-1473966968600-fa801b869a1a?w=600&auto=format&fit=crop&q=80", true);

            ProductEntity p3 = new ProductEntity(null, c3, "Áo Khoác Bomber Minimalist Đen", 
                "Áo khoác phong cách phi công trẻ trung, cản gió và chống nước nhẹ, lớp lót dù cách nhiệt hoàn hảo cho mùa thu đông.", 
                690000.0, 30, "https://images.unsplash.com/photo-1551028719-00167b16eac5?w=600&auto=format&fit=crop&q=80", true);

            ProductEntity p4 = new ProductEntity(null, c4, "Sneaker Retro Chunky White", 
                "Đế cao su đàn hồi êm ái, da tổng hợp cao cấp thoáng khí, phong cách đường phố năng động và nâng chiều cao 4cm.", 
                890000.0, 25, "https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=600&auto=format&fit=crop&q=80", true);

            ProductEntity p5 = new ProductEntity(null, c5, "Ví Da Bò Nappa Khắc Tên", 
                "Da bò thật 100% nhập khẩu, thiết kế mỏng nhẹ nhiều ngăn đựng thẻ tiện lợi, kèm hộp quà sang trọng.", 
                320000.0, 60, "https://images.unsplash.com/photo-1627123424574-724758594e93?w=600&auto=format&fit=crop&q=80", true);

            ProductEntity p6 = new ProductEntity(null, c1, "Áo Sơ Mi Denim Vintage Indigo", 
                "Vải jean bò wash mềm mại, màu sắc phong trần cá tính, nút kim loại khắc logo thương hiệu sắc sảo.", 
                420000.0, 35, "https://images.unsplash.com/photo-1602810318383-e386cc2a3ccf?w=600&auto=format&fit=crop&q=80", true);

            ProductEntity p7 = new ProductEntity(null, c3, "Áo Măng Tô Dạ Cổ Bẻ Dáng Dài", 
                "Chất liệu dạ len dày dặn giữ ấm vượt trội, phong cách quý ông Châu Âu thanh lịch, thích hợp đi làm và du lịch.", 
                1250000.0, 15, "https://images.unsplash.com/photo-1544441893-675973e31985?w=600&auto=format&fit=crop&q=80", true);

            ProductEntity p8 = new ProductEntity(null, c5, "Thắt Lưng Da Khóa Kim Tự Động", 
                "Mặt khóa hợp kim mạ crom sáng bóng chống xước, dây da 2 mặt cao cấp dễ phối với cả quần âu và jean.", 
                280000.0, 45, "https://images.unsplash.com/photo-1624222247344-550fb60583dc?w=600&auto=format&fit=crop&q=80", true);

            productRepository.save(p1);
            productRepository.save(p2);
            productRepository.save(p3);
            productRepository.save(p4);
            productRepository.save(p5);
            productRepository.save(p6);
            productRepository.save(p7);
            productRepository.save(p8);

            System.out.println(">> [DataInitializer] Đã tạo 8 sản phẩm mẫu");
        }
    }
}
