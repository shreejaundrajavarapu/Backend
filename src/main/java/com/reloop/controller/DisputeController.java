package com.reloop.controller;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.reloop.dto.ApiDtos.DisputeCreateRequest;
import com.reloop.dto.ApiDtos.DisputeResolutionRequest;
import com.reloop.dto.ApiDtos.DisputeResponse;
import com.reloop.entity.Dispute;
import com.reloop.entity.User;
import com.reloop.security.CurrentUserService;
import com.reloop.service.ApiDtoMapper;
import com.reloop.service.DisputeService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping
@RequiredArgsConstructor
public class DisputeController {

    private final DisputeService disputeService;
    private final CurrentUserService currentUserService;
    private final ApiDtoMapper dtoMapper;

    @PostMapping("/api/exchanges/{exchangeId}/disputes")
    public ResponseEntity<DisputeResponse> createDispute(
            @PathVariable Long exchangeId,
            @RequestBody DisputeCreateRequest request) {

        Long userId = currentUserService.getCurrentUser().getId();
        Dispute created = disputeService.createDispute(
                userId,
                exchangeId,
                request != null ? request.reason() : null,
                request != null ? request.description() : null,
                request != null ? request.evidenceUrl() : null);

        return ResponseEntity.status(HttpStatus.CREATED).body(dtoMapper.toDispute(created));
    }

    @GetMapping("/api/disputes/my")
    public ResponseEntity<List<DisputeResponse>> getMyDisputes() {
        Long userId = currentUserService.getCurrentUser().getId();
        List<DisputeResponse> disputes = disputeService.getDisputesForUser(userId)
                .stream()
                .map(dtoMapper::toDispute)
                .toList();
        return ResponseEntity.ok(disputes);
    }

    @GetMapping("/api/disputes")
    public ResponseEntity<List<DisputeResponse>> getAllDisputes() {
        User currentUser = currentUserService.getCurrentUser();
        List<Dispute> items = currentUserService.isStaff(currentUser)
                ? disputeService.getAllDisputes()
                : disputeService.getDisputesForUser(currentUser.getId());
        return ResponseEntity.ok(items.stream().map(dtoMapper::toDispute).toList());
    }

    @PreAuthorize("hasRole('NETWORK_VERIFIER')")
    @GetMapping("/api/verifier/disputes")
    public ResponseEntity<List<DisputeResponse>> getVerifierDisputes() {
        List<DisputeResponse> disputes = disputeService.getAllDisputes()
                .stream()
                .map(dtoMapper::toDispute)
                .toList();
        return ResponseEntity.ok(disputes);
    }

    @PreAuthorize("hasRole('NETWORK_VERIFIER')")
    @PatchMapping("/api/verifier/disputes/{disputeId}/resolve")
    public ResponseEntity<DisputeResponse> resolveDispute(
            @PathVariable Long disputeId,
            @RequestBody DisputeResolutionRequest request) {

        Long verifierId = currentUserService.getCurrentUser().getId();
        Dispute resolved = disputeService.resolveDispute(
                verifierId,
                disputeId,
                request != null ? request.decision() : null,
                request != null ? request.resolutionNotes() : null,
                request != null ? request.verifiedQuantity() : null);

        return ResponseEntity.ok(dtoMapper.toDispute(resolved));
    }

    @PostMapping(
            path = "/api/disputes/evidence",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, String>> uploadDisputeEvidence(
            @RequestPart("file") MultipartFile file) {
        currentUserService.getCurrentUser();
        String evidenceUrl = disputeService.uploadEvidence(file);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("evidenceUrl", evidenceUrl));
    }

    @GetMapping("/api/disputes/evidence/{fileName}")
    public ResponseEntity<Resource> getDisputeEvidence(@PathVariable String fileName) {
        User currentUser = currentUserService.getCurrentUser();
        boolean isStaff = currentUserService.isStaff(currentUser);
        Path path = disputeService.getEvidencePath(fileName, currentUser.getId(), isStaff);
        Resource resource = new FileSystemResource(path);
        if (!resource.exists() || !resource.isReadable()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Evidence not found");
        }
        MediaType contentType = fileName.endsWith(".png")
                ? MediaType.IMAGE_PNG
                : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok()
                .contentType(contentType)
                .header("X-Content-Type-Options", "nosniff")
                .cacheControl(CacheControl.noCache())
                .body(resource);
    }
}
