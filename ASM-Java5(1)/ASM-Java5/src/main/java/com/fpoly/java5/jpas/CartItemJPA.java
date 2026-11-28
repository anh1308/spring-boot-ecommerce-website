package com.fpoly.java5.jpas;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.fpoly.java5.entities.CartEntity;
import com.fpoly.java5.entities.CartItemEntity;
import com.fpoly.java5.entities.ProductEntity;

@Repository
public interface CartItemJPA extends JpaRepository<CartItemEntity, Integer> {

    List<CartItemEntity> findByCart(CartEntity cart);

    Optional<CartItemEntity> findByCartAndProduct(CartEntity cart, ProductEntity product);

    void deleteByCart(CartEntity cart);
}
