package com.reloop.controller;

import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.reloop.dto.ApiDtos.MaterialListingResponse;
import com.reloop.entity.ConditionGrade;
import com.reloop.entity.ListingStatus;
import com.reloop.entity.MaterialListing;
import com.reloop.repository.MaterialListingRepository;
import com.reloop.security.CurrentUserService;
import com.reloop.service.ApiDtoMapper;
import com.reloop.service.MaterialListingService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/listings")
@RequiredArgsConstructor
public class MaterialListingController {

    private final MaterialListingService materialListingService;
    private final MaterialListingRepository materialListingRepository;
    private final CurrentUserService currentUserService;
    private final ApiDtoMapper dtoMapper;

    @PostMapping
    public ResponseEntity<MaterialListingResponse> createListing(
            @RequestParam(required = false) Long supplierId,
            @RequestBody MaterialListing listing) {

        Long effectiveSupplierId = currentUserService.resolveAndVerifyUserId(supplierId);

        MaterialListing savedListing =
                materialListingService.createListing(listing, effectiveSupplierId);

        return new ResponseEntity<>(dtoMapper.toMaterialListing(savedListing), HttpStatus.CREATED);
    }

    @GetMapping("/active")
    public ResponseEntity<List<MaterialListingResponse>> getActiveListings() {

        List<MaterialListingResponse> listings =
                materialListingRepository.findByStatus(ListingStatus.ACTIVE)
                        .stream()
                        .map(dtoMapper::toMaterialListing)
                        .toList();

        return ResponseEntity.ok(listings);
    }

    @GetMapping
    public ResponseEntity<List<MaterialListingResponse>> searchListings(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) ConditionGrade conditionGrade,
            @RequestParam(required = false) ListingStatus status,
            @RequestParam(required = false) String q) {

        ListingStatus effectiveStatus = status != null ? status : ListingStatus.ACTIVE;
        String categoryFilter = normalize(category);
        String locationFilter = normalize(location);
        String queryFilter = normalize(q);

        List<MaterialListingResponse> listings =
                materialListingRepository.findByStatus(effectiveStatus)
                        .stream()
                        .filter(m -> categoryFilter == null || containsIgnoreCase(m.getCategory(), categoryFilter))
                        .filter(m -> locationFilter == null || containsIgnoreCase(m.getLocation(), locationFilter))
                        .filter(m -> conditionGrade == null || m.getConditionGrade() == conditionGrade)
                        .filter(m -> queryFilter == null
                                || containsIgnoreCase(m.getCategory(), queryFilter)
                                || containsIgnoreCase(m.getDescription(), queryFilter)
                                || containsIgnoreCase(m.getComposition(), queryFilter)
                                || containsIgnoreCase(m.getLocation(), queryFilter))
                        .map(dtoMapper::toMaterialListing)
                        .toList();

        return ResponseEntity.ok(listings);
    }

    @GetMapping("/my")
    public ResponseEntity<List<MaterialListingResponse>> getMyListings() {
        Long userId = currentUserService.getCurrentUser().getId();
        List<MaterialListingResponse> listings =
                materialListingRepository.findBySupplier_User_Id(userId)
                        .stream()
                        .map(dtoMapper::toMaterialListing)
                        .toList();

        return ResponseEntity.ok(listings);
    }

    @GetMapping("/{id}")
    public ResponseEntity<MaterialListingResponse> getListingById(@PathVariable Long id) {
        MaterialListing listing = materialListingRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Listing not found"));
        return ResponseEntity.ok(dtoMapper.toMaterialListing(listing));
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim().toLowerCase(Locale.ROOT);
    }

    private boolean containsIgnoreCase(String source, String needleLower) {
        return source != null && source.toLowerCase(Locale.ROOT).contains(needleLower);
    }
}
