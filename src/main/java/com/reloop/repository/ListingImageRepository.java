package com.reloop.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.reloop.entity.ListingImage;

public interface ListingImageRepository
        extends JpaRepository<ListingImage, Long> {

    List<ListingImage> findByMaterialListing_Id(Long listingId);

    java.util.Optional<ListingImage> findByFileUrl(String fileUrl);
}