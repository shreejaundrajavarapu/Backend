
package com.reloop.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.reloop.entity.ListingFlag;
import com.reloop.entity.ListingFlagStatus;
import com.reloop.service.ListingFlagService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/listing-flags")
@RequiredArgsConstructor
public class ListingFlagController {

    private final ListingFlagService listingFlagService;

    // Report a listing
    @PostMapping
    public ResponseEntity<ListingFlag> reportListing(
            @RequestParam Long userId,
            @RequestParam Long listingId,
            @RequestParam String reason) {

        ListingFlag flag = listingFlagService.reportListing(
                userId, listingId, reason);

        return new ResponseEntity<>(flag, HttpStatus.CREATED);
    }

    // Network Verifier reviews a flag
    @PatchMapping("/{flagId}/review")
    public ResponseEntity<ListingFlag> reviewFlag(
            @PathVariable Long flagId,
            @RequestParam Long verifierId,
            @RequestParam ListingFlagStatus status,
            @RequestParam(required = false) String resolutionNotes) {

        ListingFlag flag = listingFlagService.reviewFlag(
                verifierId, flagId, status, resolutionNotes);

        return ResponseEntity.ok(flag);
    }
}
