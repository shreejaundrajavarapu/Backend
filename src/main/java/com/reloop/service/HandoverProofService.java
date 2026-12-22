
package com.reloop.service;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.reloop.entity.*;
import com.reloop.repository.*;

@Service
public class HandoverProofService {

    private static final long MAX_PROOF_SIZE_BYTES = 5L * 1024 * 1024;
    private static final Pattern PROOF_FILE_NAME =
            Pattern.compile("handover-[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.(jpg|png|webp)");

    private final HandoverProofRepository proofRepository;
    private final ExchangeRepository exchangeRepository;
    private final UserRepository userRepository;
    private final Path uploadDirectory;

    public HandoverProofService(
            HandoverProofRepository proofRepository,
            ExchangeRepository exchangeRepository,
            UserRepository userRepository,
            @Value("${app.upload-dir:${user.home}/reloop-uploads}") String uploadDirectory) {
        this.proofRepository = proofRepository;
        this.exchangeRepository = exchangeRepository;
        this.userRepository = userRepository;
        this.uploadDirectory = Path.of(uploadDirectory).toAbsolutePath().normalize();
    }

    @Transactional
    public HandoverProof createProof(
            Long userId,
            Long exchangeId,
            String proofUrl) {

        userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Exchange exchange = exchangeRepository.findById(exchangeId)
                .orElseThrow(() -> new RuntimeException("Exchange not found"));

        validateParticipant(userId, exchange);

        if (exchange.getStatus() != ExchangeStatus.SCHEDULED) {
            throw new RuntimeException(
                    "Proof can only be added for scheduled exchanges");
        }

        if (proofUrl == null || proofUrl.isBlank()) {
            throw new RuntimeException("Proof URL is required");
        }

        if (proofRepository.findByExchange_Id(exchangeId).isPresent()) {
            throw new RuntimeException("Handover proof already exists");
        }

        HandoverProof proof = new HandoverProof();
        proof.setExchange(exchange);
        proof.setProofUrl(proofUrl.trim());
        proof.setSupplierConfirmed(false);
        proof.setBuyerConfirmed(false);

        return proofRepository.save(proof);
    }

    @Transactional
    public HandoverProof confirmHandover(
            Long userId,
            Long exchangeId,
            BigDecimal actualQuantity) {

        userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Exchange exchange = exchangeRepository.findById(exchangeId)
                .orElseThrow(() -> new RuntimeException("Exchange not found"));

        validateParticipant(userId, exchange);

        if (exchange.getStatus() != ExchangeStatus.SCHEDULED) {
            throw new RuntimeException(
                    "Only scheduled exchanges can be confirmed");
        }

        if (actualQuantity == null ||
                actualQuantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Invalid handover quantity");
        }

        HandoverProof proof = proofRepository.findByExchange_Id(exchangeId)
                .orElseThrow(() -> new RuntimeException(
                        "Handover proof not found. Create proof first"));

        Long buyerId = exchange.getExchangeRequest().getBuyer().getId();

        if (userId.equals(buyerId)) {

            if (Boolean.TRUE.equals(proof.getBuyerConfirmed())) {
                throw new RuntimeException(
                        "Buyer has already confirmed");
            }

            proof.setBuyerQty(actualQuantity);
            proof.setBuyerConfirmed(true);

        } else {

            if (Boolean.TRUE.equals(proof.getSupplierConfirmed())) {
                throw new RuntimeException(
                        "Supplier has already confirmed");
            }

            proof.setSupplierQty(actualQuantity);
            proof.setSupplierConfirmed(true);
        }

        if (Boolean.TRUE.equals(proof.getBuyerConfirmed()) &&
                Boolean.TRUE.equals(proof.getSupplierConfirmed())) {

            proof.setConfirmedAt(LocalDateTime.now());

            if (proof.getBuyerQty().compareTo(
                    proof.getSupplierQty()) == 0) {

                // Wait for Network Verifier approval
                exchange.setStatus(ExchangeStatus.HANDED_OVER);

            } else {

                exchange.setStatus(ExchangeStatus.DISPUTED);

                proof.setDiscrepancyNotes(
                        "Supplier quantity and buyer quantity do not match");
            }

            exchangeRepository.save(exchange);
        }

        return proofRepository.save(proof);
    }

    private void validateParticipant(Long userId, Exchange exchange) {

        Long buyerId = exchange.getExchangeRequest()
                .getBuyer().getId();

        Long supplierId = exchange.getExchangeRequest()
                .getMaterialListing()
                .getSupplier()
                .getUser()
                .getId();

        if (!userId.equals(buyerId) && !userId.equals(supplierId)) {
            throw new AccessDeniedException(
                    "You are not part of this exchange");
        }
    }

    @Transactional
    public HandoverProof uploadProofPhoto(Long userId, Long exchangeId, MultipartFile file) {
        Exchange exchange = exchangeRepository.findById(exchangeId)
                .orElseThrow(() -> new IllegalArgumentException("Exchange not found"));

        validateParticipant(userId, exchange);

        if (exchange.getStatus() != ExchangeStatus.SCHEDULED) {
            throw new IllegalStateException("Handover photos can only be uploaded for scheduled exchanges");
        }
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Select a handover photograph to upload");
        }
        if (file.getSize() > MAX_PROOF_SIZE_BYTES) {
            throw new IllegalArgumentException("Handover photograph must be 5 MB or smaller");
        }

        String contentType = file.getContentType();
        String extension = switch (contentType == null ? "" : contentType.toLowerCase(Locale.ROOT)) {
            case "image/jpeg", "image/jpg" -> "jpg";
            case "image/png" -> "png";
            case "image/webp" -> "webp";
            default -> throw new IllegalArgumentException(
                    "Unsupported handover photo format. Allowed: JPG, JPEG, PNG, WebP");
        };

        try {
            byte[] bytes = file.getBytes();
            if (!hasValidSignature(bytes, extension)) {
                throw new IllegalArgumentException("Handover photo content does not match its declared file type");
            }
            Files.createDirectories(uploadDirectory);
            String fileName = "handover-" + UUID.randomUUID() + "." + extension;
            Path destination = uploadDirectory.resolve(fileName).normalize();
            if (!destination.startsWith(uploadDirectory)) {
                throw new IllegalStateException("Invalid handover storage path");
            }
            file.transferTo(destination);

            String fileUrl = "/api/handover-proofs/files/" + fileName;
            HandoverProof proof = proofRepository.findByExchange_Id(exchangeId).orElseGet(() -> {
                HandoverProof created = new HandoverProof();
                created.setExchange(exchange);
                created.setSupplierConfirmed(false);
                created.setBuyerConfirmed(false);
                return created;
            });

            Long buyerId = exchange.getExchangeRequest().getBuyer().getId();
            if (userId.equals(buyerId)) {
                proof.setBuyerProofUrl(fileUrl);
            } else {
                proof.setSupplierProofUrl(fileUrl);
            }
            if (proof.getProofUrl() == null || proof.getProofUrl().isBlank()) {
                proof.setProofUrl(fileUrl);
            }
            return proofRepository.save(proof);
        } catch (IOException ex) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "Unable to store handover photograph", ex);
        }
    }

    @Transactional(readOnly = true)
    public Path getProofFilePath(String fileName, Long currentUserId, boolean isStaff) {
        if (fileName == null || !PROOF_FILE_NAME.matcher(fileName).matches()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Handover photo not found");
        }
        String fileUrl = "/api/handover-proofs/files/" + fileName;
        HandoverProof proof = proofRepository
                .findFirstByProofUrlOrBuyerProofUrlOrSupplierProofUrl(fileUrl, fileUrl, fileUrl)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Handover photo not found"));

        if (!isStaff) {
            validateParticipant(currentUserId, proof.getExchange());
        }

        Path imagePath = uploadDirectory.resolve(fileName).normalize();
        if (!imagePath.startsWith(uploadDirectory) || !Files.isRegularFile(imagePath)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Handover photo not found");
        }
        return imagePath;
    }

    private boolean hasValidSignature(byte[] bytes, String extension) {
        return switch (extension) {
            case "jpg" -> bytes.length >= 3
                    && (bytes[0] & 0xff) == 0xff
                    && (bytes[1] & 0xff) == 0xd8
                    && (bytes[2] & 0xff) == 0xff;
            case "png" -> bytes.length >= 8
                    && (bytes[0] & 0xff) == 0x89
                    && bytes[1] == 0x50
                    && bytes[2] == 0x4e
                    && bytes[3] == 0x47
                    && bytes[4] == 0x0d
                    && bytes[5] == 0x0a
                    && bytes[6] == 0x1a
                    && bytes[7] == 0x0a;
            case "webp" -> bytes.length >= 12
                    && bytes[0] == 'R'
                    && bytes[1] == 'I'
                    && bytes[2] == 'F'
                    && bytes[3] == 'F'
                    && bytes[8] == 'W'
                    && bytes[9] == 'E'
                    && bytes[10] == 'B'
                    && bytes[11] == 'P';
            default -> false;
        };
    }
}
