package com.reloop.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.reloop.entity.ExchangeRequest;
import com.reloop.entity.ExchangeRequestStatus;

public interface ExchangeRequestRepository
        extends JpaRepository<ExchangeRequest, Long> {

    List<ExchangeRequest> findByBuyer_Id(Long buyerId);

    List<ExchangeRequest> findByMaterialListing_Supplier_Id(Long supplierId);

    List<ExchangeRequest> findByStatus(ExchangeRequestStatus status);
}