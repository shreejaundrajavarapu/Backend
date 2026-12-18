
package com.reloop.controller;

import java.math.BigDecimal;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.reloop.entity.HandoverProof;
import com.reloop.service.HandoverProofService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/handover-proofs")
@RequiredArgsConstructor
public class HandoverProofController {

    private final HandoverProofService handoverProofService;

    @PostMapping
    public ResponseEntity<HandoverProof> createProof(
            @RequestParam Long userId,
            @RequestParam Long exchangeId,
            @RequestParam String proofUrl) {

        HandoverProof proof = handoverProofService.createProof(
                userId, exchangeId, proofUrl);

        return new ResponseEntity<>(proof, HttpStatus.CREATED);
    }

    @PostMapping("/{exchangeId}/confirm")
    public ResponseEntity<HandoverProof> confirmHandover(
            @PathVariable Long exchangeId,
            @RequestParam Long userId,
            @RequestBody Map<String, BigDecimal> body) {

        HandoverProof proof = handoverProofService.confirmHandover(
                userId,
                exchangeId,
                body.get("actualQuantity"));

        return ResponseEntity.ok(proof);
    }
}
