package com.example.inventorymngt.entity;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OrderRepo extends JpaRepository<OrderEntity, Long> {

    List<OrderEntity> findAllByOrderByCreatedAtDesc();

    List<OrderEntity> findByUserIdOrderByCreatedAtDesc(Long userId);

    // Locks the order row so that two concurrent cancellations cannot both see status CREATED
    // and restore the stock twice.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from OrderEntity o where o.id = :id")
    Optional<OrderEntity> findByIdForUpdate(@Param("id") Long id);
}
