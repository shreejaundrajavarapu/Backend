package com.reloop.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.reloop.entity.ListingFlag;
import com.reloop.entity.ListingFlagStatus;

public interface ListingFlagRepository
        extends JpaRepository<ListingFlag, Long> {

    List<ListingFlag> findByStatus(ListingFlagStatus status);

    List<ListingFlag> findByMaterialListing_Id(Long listingId);

    boolean existsByMaterialListing_IdAndReporter_IdAndStatus(
            Long listingId,
            Long reporterId,
            ListingFlagStatus status);
}