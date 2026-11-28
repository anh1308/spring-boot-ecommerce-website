package com.fpoly.java5.jpas;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.fpoly.java5.entities.CartEntity;
import com.fpoly.java5.entities.UserEntity;

@Repository
public interface CartJPA extends JpaRepository<CartEntity, Integer> {

    Optional<CartEntity> findByUser(UserEntity user);
}
