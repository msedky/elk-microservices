package com.example.sync.repository;

import com.example.sync.model.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    /**
     * Returns products inserted/updated today that have not yet been synced to ES.
     * Uses pagination to avoid loading millions of rows at once.
     */
    @Query("""
            SELECT p FROM Product p
            WHERE p.syncedToEs = false
              AND p.createdAt >= :startOfDay
              AND p.createdAt < :endOfDay
            ORDER BY p.id ASC
            """)
    Page<Product> findUnSyncedForDay(
            LocalDateTime startOfDay,
            LocalDateTime endOfDay,
            Pageable pageable);

    /**
     * Bulk-mark rows as synced after a successful ES bulk index.
     */
    @Modifying
    @Query("UPDATE Product p SET p.syncedToEs = true WHERE p.id IN :ids")
    void markAsSynced(List<Long> ids);
}
