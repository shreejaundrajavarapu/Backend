package com.reloop.controller;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.Map;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.reloop.dto.ApiDtos.HandoverProofResponse;
import com.reloop.entity.Exchange;
import com.reloop.entity.HandoverProof;
import com.reloop.entity.User;
import com.reloop.repository.ExchangeRepository;
import com.reloop.repository.HandoverProofRepository;
import com.reloop.security.CurrentUserService;
import com.reloop.service.ApiDtoMapper;
import com.reloop.service.HandoverProofService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/handover-proofs")
@RequiredArgsConstructor
public class HandoverProofController {

    private final HandoverProofService handoverProofService;
    private final HandoverProofRepository proofRepository;
    private final ExchangeRepository exchangeRepository;
    private final CurrentUserService currentUserService;
    private final ApiDtoMapper dtoMapper;

    @PostMapping
    public ResponseEntity<HandoverProofResponse> createProof(
            @RequestParam(required = false) Long userId,
            @RequestParam Long exchangeId,
            @RequestParam String proofUrl) {

        Long effectiveUserId = currentUserService.resolveAndVerifyUserId(userId);

        HandoverProof proof = handoverProofService.createProof(
                effectiveUserId, exchangeId, proofUrl);

        return new ResponseEntity<>(dtoMapper.toHandoverProof(proof), HttpStatus.CREATED);
    }

    @GetMapping("/{exchangeId}")
    public ResponseEntity<HandoverProofResponse> getProofByExchangeId(@PathVariable Long exchangeId) {
        User currentUser = currentUserService.getCurrentUser();
        Exchange exchange = exchangeRepository.findById(exchangeId)
                .orElseThrow(() -> new RuntimeException("Exchange not found"));

        Long buyerId = exchange.getExchangeRequest().getBuyer().getId();
        Long supplierUserId = exchange.getExchangeRequest().getMaterialListing().getSupplier().getUser().getId();
        if (!currentUser.getId().equals(buyerId)
                && !currentUser.getId().equals(supplierUserId)
                && !currentUserService.isStaff(currentUser)) {
            throw new AccessDeniedException("You are not part of this exchange");
        }

        return proofRepository.findByExchange_Id(exchangeId)
                .map(proof -> ResponseEntity.ok(dtoMapper.toHandoverProof(proof)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/{exchangeId}/confirm")
    public ResponseEntity<HandoverProofResponse> confirmHandover(
            @PathVariable Long exchangeId,
            @RequestParam(required = false) Long userId,
            @RequestBody Map<String, BigDecimal> body) {

        Long effectiveUserId = currentUserService.resolveAndVerifyUserId(userId);

        HandoverProof proof = handoverProofService.confirmHandover(
                effectiveUserId,
                exchangeId,
                body != null ? body.get("actualQuantity") : null);

        return ResponseEntity.ok(dtoMapper.toHandoverProof(proof));
    }

    @PostMapping(
            path = "/{exchangeId}/upload",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<HandoverProofResponse> uploadProofPhoto(
            @PathVariable Long exchangeId,
            @RequestPart("file") MultipartFile file) {
        Long userId = currentUserService.getCurrentUser().getId();
        HandoverProof proof = handoverProofService.uploadProofPhoto(userId, exchangeId, file);
        return ResponseEntity.status(HttpStatus.CREATED).body(dtoMapper.toHandoverProof(proof));
    }

    @GetMapping("/files/{fileName}")
    public ResponseEntity<Resource> getProofFile(@PathVariable String fileName) {
        User currentUser = currentUserService.getCurrentUser();
        Path path = handoverProofService.getProofFilePath(
                fileName, currentUser.getId(), currentUserService.isStaff(currentUser));
        Resource resource = new FileSystemResource(path);
        if (!resource.exists() || !resource.isReadable()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Handover photo not found");
        }
        String ext = fileName.substring(fileName.lastIndexOf('.') + 1);
        MediaType contentType = switch (ext) {
            case "png" -> MediaType.IMAGE_PNG;
            case "webp" -> MediaType.parseMediaType("image/webp");
            default -> MediaType.IMAGE_JPEG;
        };
        return ResponseEntity.ok()
                .contentType(contentType)
                .header("X-Content-Type-Options", "nosniff")
                .cacheControl(CacheControl.noCache())
                .body(resource);
    }
}
