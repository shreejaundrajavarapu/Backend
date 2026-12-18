package com.reloop.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.reloop.entity.MaterialListing;
import com.reloop.entity.ListingStatus;

public interface MaterialListingRepository
        extends JpaRepository<MaterialListing, Long> {

    List<MaterialListing> findBySupplier_Id(Long supplierId);

    List<MaterialListing> findByStatus(ListingStatus status);

    List<MaterialListing> findByCategory(String category);
}