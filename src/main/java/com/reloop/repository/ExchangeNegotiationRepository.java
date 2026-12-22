package com.reloop.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.reloop.entity.ExchangeNegotiation;

public interface ExchangeNegotiationRepository
        extends JpaRepository<ExchangeNegotiation, Long> {

    Optional<ExchangeNegotiation> findTopByExchangeRequest_IdOrderByIdDesc(Long requestId);

    List<ExchangeNegotiation> findByExchangeRequest_IdOrderByIdAsc(Long requestId);
}