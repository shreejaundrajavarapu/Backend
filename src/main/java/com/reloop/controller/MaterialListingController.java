
package com.reloop.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.reloop.entity.MaterialListing;
import com.reloop.entity.ListingStatus;
import com.reloop.repository.MaterialListingRepository;
import com.reloop.service.MaterialListingService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/listings")
@RequiredArgsConstructor
public class MaterialListingController {

    private final MaterialListingService materialListingService;
    private final MaterialListingRepository materialListingRepository;

    @PostMapping
    public ResponseEntity<MaterialListing> createListing(
            @RequestParam Long supplierId,
            @RequestBody MaterialListing listing) {

        MaterialListing savedListing =
                materialListingService.createListing(listing, supplierId);

        return new ResponseEntity<>(savedListing, HttpStatus.CREATED);
    }

    @GetMapping("/active")
    public ResponseEntity<List<MaterialListing>> getActiveListings() {

        List<MaterialListing> listings =
                materialListingRepository.findByStatus(ListingStatus.ACTIVE);

        return ResponseEntity.ok(listings);
    }
}
