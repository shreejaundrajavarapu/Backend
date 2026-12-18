package com.reloop.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.reloop.dto.CircularityReportResponse;
import com.reloop.entity.Exchange;
import com.reloop.entity.ExchangeStatus;
import com.reloop.repository.ExchangeRepository;
import com.reloop.repository.MaterialListingRepository;
import com.reloop.repository.ExchangeRequestRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CircularityReportService {

    private final ExchangeRepository exchangeRepository;
    private final MaterialListingRepository materialListingRepository;
    private final ExchangeRequestRepository exchangeRequestRepository;

    @Transactional(readOnly = true)
    public List<CircularityReportResponse> getCircularityReport() {

        Map<String, CircularityReportResponse> report = new TreeMap<>();

        // Total listed quantity
        List<Object[]> listedData =
                materialListingRepository.getTotalListedQuantityByCategory();

        for (Object[] row : listedData) {

            String category = (String) row[0];
            BigDecimal quantity = (BigDecimal) row[1];

            report.put(category, new CircularityReportResponse(
                    category,
                    quantity,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO
            ));
        }

        // Total requested quantity
        List<Object[]> requestedData =
                exchangeRequestRepository.getTotalRequestedQuantityByCategory();

        for (Object[] row : requestedData) {

            String category = (String) row[0];
            BigDecimal quantity = (BigDecimal) row[1];

            CircularityReportResponse response =
                    report.computeIfAbsent(category,
                            key -> new CircularityReportResponse(
                                    key,
                                    BigDecimal.ZERO,
                                    BigDecimal.ZERO,
                                    BigDecimal.ZERO,
                                    BigDecimal.ZERO
                            ));

            response.setTotalRequestedQuantity(quantity);
        }

        // Completed exchanges only
        List<Exchange> exchanges =
                exchangeRepository.findExchangesForReport(
                        ExchangeStatus.COMPLETED);

        for (Exchange exchange : exchanges) {

            String category = exchange.getExchangeRequest()
                    .getMaterialListing().getCategory();

            CircularityReportResponse response =
                    report.computeIfAbsent(category,
                            key -> new CircularityReportResponse(
                                    key,
                                    BigDecimal.ZERO,
                                    BigDecimal.ZERO,
                                    BigDecimal.ZERO,
                                    BigDecimal.ZERO
                            ));

            BigDecimal quantity = exchange.getAgreedQty();

            response.setTotalExchangedQuantity(
                    response.getTotalExchangedQuantity().add(quantity));

            response.setTotalVerifiedQuantity(
                    response.getTotalVerifiedQuantity().add(quantity));
        }

        return List.copyOf(report.values());
    }
}