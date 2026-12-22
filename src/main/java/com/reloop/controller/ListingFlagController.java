package com.reloop.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.reloop.dto.ApiDtos.ListingFlagResponse;
import com.reloop.entity.ListingFlag;
import com.reloop.entity.ListingFlagStatus;
import com.reloop.security.CurrentUserService;
import com.reloop.service.ApiDtoMapper;
import com.reloop.service.ListingFlagService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/listing-flags")
@RequiredArgsConstructor
public class ListingFlagController {

    private final ListingFlagService listingFlagService;
    private final CurrentUserService currentUserService;
    private final ApiDtoMapper dtoMapper;

    // Report a listing
    @PreAuthorize("hasRole('BUYER')")
    @PostMapping
    public ResponseEntity<ListingFlagResponse> reportListing(
            @RequestParam(required = false) Long userId,
            @RequestParam Long listingId,
            @RequestParam String reason) {

        Long effectiveUserId = currentUserService.resolveAndVerifyUserId(userId);

        ListingFlag flag = listingFlagService.reportListing(
                effectiveUserId, listingId, reason);

        return new ResponseEntity<>(dtoMapper.toListingFlag(flag), HttpStatus.CREATED);
    }

    // Network Verifier reviews a flag
    @PreAuthorize("hasRole('NETWORK_VERIFIER')")
    @PatchMapping("/{flagId}/review")
    public ResponseEntity<ListingFlagResponse> reviewFlag(
            @PathVariable Long flagId,
            @RequestParam(required = false) Long verifierId,
            @RequestParam ListingFlagStatus status,
            @RequestParam(required = false) String resolutionNotes) {

        Long effectiveVerifierId = currentUserService.resolveAndVerifyUserId(verifierId);

        ListingFlag flag = listingFlagService.reviewFlag(
                effectiveVerifierId, flagId, status, resolutionNotes);

        return ResponseEntity.ok(dtoMapper.toListingFlag(flag));
    }
}
