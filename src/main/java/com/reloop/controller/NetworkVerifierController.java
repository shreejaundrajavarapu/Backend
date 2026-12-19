
package com.reloop.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.reloop.entity.ListingFlag;
import com.reloop.entity.ListingFlagStatus;
import com.reloop.entity.Exchange;
import com.reloop.service.NetworkVerifierService;

import lombok.RequiredArgsConstructor;
import com.reloop.entity.BusinessProfile;
import com.reloop.entity.VerificationStatus;
@RestController
@RequestMapping("/api/verifier")
@RequiredArgsConstructor
public class NetworkVerifierController {

    private final NetworkVerifierService networkVerifierService;

    @PatchMapping("/flags/{flagId}/review")
    public ResponseEntity<ListingFlag> reviewFlag(
            @PathVariable Long flagId,
            @RequestParam Long verifierId,
            @RequestParam ListingFlagStatus decision,
            @RequestParam(required = false) String notes) {

        ListingFlag flag = networkVerifierService.reviewFlag(
                verifierId, flagId, decision, notes);

        return ResponseEntity.ok(flag);
    }
    @PatchMapping("/suppliers/{profileId}/review")
    public ResponseEntity<BusinessProfile> reviewSupplier(
            @PathVariable Long profileId,
            @RequestParam Long verifierId,
            @RequestParam VerificationStatus decision,
            @RequestParam(required = false) String notes) {

        BusinessProfile profile =
                networkVerifierService.reviewSupplier(
                        verifierId, profileId, decision, notes);

        return ResponseEntity.ok(profile);
    }
    @PatchMapping("/exchanges/{exchangeId}/verify")
    public ResponseEntity<Exchange> verifyExchange(
            @PathVariable Long exchangeId,
            @RequestParam Long verifierId) {

        Exchange exchange =
                networkVerifierService.verifyCompletedExchange(
                        verifierId, exchangeId);

        return ResponseEntity.ok(exchange);
    }
}
