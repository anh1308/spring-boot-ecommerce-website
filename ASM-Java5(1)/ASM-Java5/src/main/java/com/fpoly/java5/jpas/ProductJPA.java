package com.fpoly.java5.jpas;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;
import com.fpoly.java5.entities.ProductEntity;

@Repository
public interface ProductJPA extends JpaRepository<ProductEntity, Integer> {

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("SELECT p FROM ProductEntity p WHERE p.productId = :productId")
        Optional<ProductEntity> findByIdForUpdate(@Param("productId") Integer productId);

    List<ProductEntity> findByIsActiveTrueOrderByProductIdDesc();

    List<ProductEntity> findTop4ByIsActiveTrueOrderByProductIdDesc();

    List<ProductEntity> findTop8ByIsActiveTrueOrderByProductIdDesc();

    List<ProductEntity> findTop5ByOrderByCreatedAtDesc();

    List<ProductEntity> findTop4ByIsActiveTrueAndCategoryCategoryIdAndProductIdNot(Integer categoryId, Integer productId);

    @Query("SELECT p FROM ProductEntity p WHERE p.isActive = true " +
           "AND (:categoryId IS NULL OR p.category.categoryId = :categoryId) " +
           "AND (:keyword IS NULL " +
           "     OR LOWER(p.productName) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "     OR LOWER(p.description) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "     OR LOWER(p.category.categoryName) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "     OR p.category.categoryId IN :matchedCatIds)")
    Page<ProductEntity> searchProducts(
            @Param("keyword") String keyword,
            @Param("categoryId") Integer categoryId,
            @Param("matchedCatIds") List<Integer> matchedCatIds,
            Pageable pageable);

    @Query("SELECT p FROM ProductEntity p WHERE p.isActive = true " +
           "AND (:categoryId IS NULL OR p.category.categoryId = :categoryId) " +
           "AND (:keyword IS NULL " +
           "     OR LOWER(p.productName) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "     OR LOWER(p.description) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "     OR LOWER(p.category.categoryName) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "     OR p.category.categoryId IN :matchedCatIds)")
    List<ProductEntity> searchProductsList(
            @Param("keyword") String keyword,
            @Param("categoryId") Integer categoryId,
            @Param("matchedCatIds") List<Integer> matchedCatIds);

    List<ProductEntity> findAllByOrderByProductIdDesc();

    long countByIsActiveTrue();

    long countByCategoryCategoryId(Integer categoryId);
}
