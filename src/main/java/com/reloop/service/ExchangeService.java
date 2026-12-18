package com.reloop.service;

import java.math.BigDecimal;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.reloop.entity.*;
import com.reloop.repository.*;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ExchangeService {

    private final ExchangeRepository exchangeRepository;
    private final ExchangeRequestRepository requestRepository;
    private final UserRepository userRepository;

    @Transactional
    public Exchange createExchange(
            Long userId,
            Long requestId,
            BigDecimal agreedQty) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        ExchangeRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Exchange request not found"));

        Long buyerId = request.getBuyer().getId();
        Long supplierId = request.getMaterialListing().getSupplier().getId();

        if (!userId.equals(buyerId) && !userId.equals(supplierId)) {
            throw new RuntimeException("You are not part of this request");
        }

        if (request.getStatus() != ExchangeRequestStatus.ACCEPTED) {
            throw new RuntimeException("Request must be accepted before creating an exchange");
        }

        if (exchangeRepository.findByExchangeRequest_Id(requestId).isPresent()) {
            throw new RuntimeException("Exchange already exists for this request");
        }

        if (agreedQty == null
                || agreedQty.compareTo(BigDecimal.ZERO) <= 0
                || agreedQty.compareTo(
                        request.getMaterialListing().getAvailableQuantity()) > 0) {
            throw new RuntimeException("Invalid agreed quantity");
        }

        Exchange exchange = new Exchange();
        exchange.setExchangeRequest(request);
        exchange.setAgreedQty(agreedQty);
        exchange.setStatus(ExchangeStatus.SCHEDULED);

        return exchangeRepository.save(exchange);
    }
}