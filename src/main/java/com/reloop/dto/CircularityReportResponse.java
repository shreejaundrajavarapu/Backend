package com.reloop.dto;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CircularityReportResponse {

    private String category;

    private BigDecimal totalListedQuantity;

    private BigDecimal totalRequestedQuantity;

    private BigDecimal totalExchangedQuantity;

    private BigDecimal totalVerifiedQuantity;
}