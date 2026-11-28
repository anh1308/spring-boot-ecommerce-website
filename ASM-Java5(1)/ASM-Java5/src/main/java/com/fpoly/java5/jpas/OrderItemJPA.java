package com.fpoly.java5.jpas;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.fpoly.java5.entities.OrderEntity;
import com.fpoly.java5.entities.OrderItemEntity;

@Repository
public interface OrderItemJPA extends JpaRepository<OrderItemEntity, Integer> {

    List<OrderItemEntity> findByOrder(OrderEntity order);
}
