package com.reloop.repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;

import com.reloop.entity.MaterialListing;
import com.reloop.entity.ListingStatus;

public interface MaterialListingRepository
        extends JpaRepository<MaterialListing, Long> {

    List<MaterialListing> findBySupplier_Id(Long supplierId);

    List<MaterialListing> findBySupplier_User_Id(Long userId);

    List<MaterialListing> findByStatus(ListingStatus status);

    @Query("SELECT m FROM MaterialListing m WHERE m.category = :category")
    List<MaterialListing> findByCategory(String category);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM MaterialListing m WHERE m.id = :id")
    Optional<MaterialListing> findByIdWithLock(@Param("id") Long id);

    @Query("SELECT m.category, SUM(m.quantity) FROM MaterialListing m GROUP BY m.category")
    List<Object[]> getTotalListedQuantityByCategory();
}