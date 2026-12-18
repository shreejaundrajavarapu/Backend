
package com.reloop.controller;

import java.math.BigDecimal;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.reloop.entity.Exchange;
import com.reloop.service.ExchangeService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/exchanges")
@RequiredArgsConstructor
public class ExchangeController {

    private final ExchangeService exchangeService;

    @PostMapping
    public ResponseEntity<Exchange> createExchange(
            @RequestParam Long userId,
            @RequestParam Long requestId,
            @RequestParam BigDecimal agreedQty) {

        Exchange exchange = exchangeService.createExchange(
                userId, requestId, agreedQty);

        return new ResponseEntity<>(exchange, HttpStatus.CREATED);
    }
}
