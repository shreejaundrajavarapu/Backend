package com.reloop.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.reloop.entity.Exchange;

public interface ExchangeRepository extends JpaRepository<Exchange, Long> {

    Optional<Exchange> findByExchangeRequest_Id(Long requestId);
}