
package com.reloop.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.reloop.entity.VerificationAction;
import com.reloop.service.BusinessProfileService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/business-profiles")
@RequiredArgsConstructor
public class BusinessProfileController {

    private final BusinessProfileService businessProfileService;

    @PatchMapping("/{profileId}/review")
    public ResponseEntity<String> reviewSupplier(
            @PathVariable Long profileId,
            @RequestParam Long adminId,
            @RequestParam VerificationAction action,
            @RequestParam(required = false) String notes) {

        businessProfileService.reviewSupplier(
                adminId, profileId, action, notes);

        return ResponseEntity.ok(
                "Supplier profile reviewed successfully");
    }
}
