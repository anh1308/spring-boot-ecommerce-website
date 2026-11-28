package com.fpoly.java5.jpas;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.fpoly.java5.entities.CategoryEntity;

@Repository
public interface CategoryJPA extends JpaRepository<CategoryEntity, Integer> {

    List<CategoryEntity> findByIsActiveTrue();

    List<CategoryEntity> findAllByOrderByCategoryIdDesc();
}
