package com.example.inventorymngt.entity;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductRepo extends JpaRepository<ProductEntitiy, Long> {

    List<ProductEntitiy> findByDeletedAtIsNull();

    Optional<ProductEntitiy> findByIdAndDeletedAtIsNull(Long id);

    // Same lookup as findByIdAndDeletedAtIsNull, but takes a row level write lock so two orders
    // placed at the same time cannot both read the same stock level and oversell it.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from ProductEntitiy p where p.id = :id and p.deletedAt is null")
    Optional<ProductEntitiy> findByIdAndDeletedAtIsNullForUpdate(@Param("id") Long id);

    // Locked lookup that ignores the soft delete flag. Cancelling an order restores stock even to
    // a product that has since been deleted, so the numbers stay correct.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from ProductEntitiy p where p.id = :id")
    Optional<ProductEntitiy> findByIdForUpdate(@Param("id") Long id);
}
