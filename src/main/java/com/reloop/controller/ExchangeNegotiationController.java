
package com.reloop.controller;

import java.math.BigDecimal;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.reloop.entity.ExchangeNegotiation;
import com.reloop.service.ExchangeNegotiationService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/negotiations")
@RequiredArgsConstructor
public class ExchangeNegotiationController {

    private final ExchangeNegotiationService negotiationService;

    @PostMapping
    public ResponseEntity<ExchangeNegotiation> createNegotiation(
            @RequestParam Long userId,
            @RequestParam Long requestId,
            @RequestParam BigDecimal proposedQuantity,
            @RequestParam(required = false) String proposedTerms) {

        ExchangeNegotiation negotiation =
                negotiationService.createNegotiation(
                        userId,
                        requestId,
                        proposedQuantity,
                        proposedTerms
                );

        return new ResponseEntity<>(
                negotiation, HttpStatus.CREATED);
    }
}
