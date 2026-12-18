package com.reloop.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.reloop.dto.CircularityReportResponse;
import com.reloop.service.CircularityReportService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class CircularityReportController {

    private final CircularityReportService circularityReportService;

    @PreAuthorize("hasAnyRole('SUPPLIER', 'NETWORK_VERIFIER', 'ADMIN')")
    @GetMapping("/circularity")
    public ResponseEntity<List<CircularityReportResponse>> getCircularityReport() {

        List<CircularityReportResponse> report =
                circularityReportService.getCircularityReport();

        return ResponseEntity.ok(report);
    }
}