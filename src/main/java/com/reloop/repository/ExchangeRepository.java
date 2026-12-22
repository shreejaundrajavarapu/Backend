package com.reloop.repository;

import java.util.Optional;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.reloop.entity.Exchange;
import com.reloop.entity.ExchangeStatus;

public interface ExchangeRepository extends JpaRepository<Exchange, Long> {

    @Query("SELECT e FROM Exchange e WHERE e.exchangeRequest.id = :requestId")
    Optional<Exchange> findByExchangeRequest_Id(Long requestId);

    List<Exchange> findByExchangeRequest_Buyer_IdOrExchangeRequest_MaterialListing_Supplier_User_IdOrderByIdDesc(
            Long buyerId, Long supplierUserId);

    @Query("""
        SELECT e
        FROM Exchange e
        JOIN FETCH e.exchangeRequest r
        JOIN FETCH r.materialListing m
        WHERE e.status = :status
        """)
    List<Exchange> findExchangesForReport(
            @Param("status") ExchangeStatus status);
}