package com.fpoly.java5.jpas;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.fpoly.java5.entities.ProductEntity;
import com.fpoly.java5.entities.ProductSizeEntity;

@Repository
public interface ProductSizeJPA extends JpaRepository<ProductSizeEntity, Integer> {

    List<ProductSizeEntity> findByProduct(ProductEntity product);

    List<ProductSizeEntity> findByProductProductId(Integer productId);

    Optional<ProductSizeEntity> findByProductProductIdAndSizeName(Integer productId, String sizeName);

    @Modifying
    @Transactional
    void deleteByProduct(ProductEntity product);
}
