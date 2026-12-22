package com.reloop.service;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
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

import com.reloop.entity.Dispute;
import com.reloop.entity.DisputeStatus;
import com.reloop.entity.Exchange;
import com.reloop.entity.ExchangeStatus;
import com.reloop.entity.Role;
import com.reloop.entity.User;
import com.reloop.repository.DisputeRepository;
import com.reloop.repository.ExchangeRepository;
import com.reloop.repository.UserRepository;
import com.reloop.repository.UserRoleRepository;

@Service
public class DisputeService {

    private static final long MAX_EVIDENCE_SIZE_BYTES = 5L * 1024 * 1024;
    private static final Pattern EVIDENCE_FILE_NAME =
            Pattern.compile("dispute-[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.(jpg|png)");

    private final DisputeRepository disputeRepository;
    private final ExchangeRepository exchangeRepository;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final NotificationService notificationService;
    private final Path uploadDirectory;

    public DisputeService(
            DisputeRepository disputeRepository,
            ExchangeRepository exchangeRepository,
            UserRepository userRepository,
            UserRoleRepository userRoleRepository,
            NotificationService notificationService,
            @Value("${app.upload-dir:${user.home}/reloop-uploads}") String uploadDirectory) {
        this.disputeRepository = disputeRepository;
        this.exchangeRepository = exchangeRepository;
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
        this.notificationService = notificationService;
        this.uploadDirectory = Path.of(uploadDirectory).toAbsolutePath().normalize();
    }

    @Transactional
    public Dispute createDispute(
            Long userId,
            Long exchangeId,
            String reason,
            String description,
            String evidenceUrl) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        Exchange exchange = exchangeRepository.findById(exchangeId)
                .orElseThrow(() -> new IllegalArgumentException("Exchange not found"));

        Long buyerId = exchange.getExchangeRequest().getBuyer().getId();
        Long supplierUserId = exchange.getExchangeRequest().getMaterialListing()
                .getSupplier().getUser().getId();

        if (!userId.equals(buyerId) && !userId.equals(supplierUserId)) {
            throw new AccessDeniedException("You are not authorized to raise a dispute for this exchange");
        }

        if (exchange.getStatus() == ExchangeStatus.CANCELLED) {
            throw new IllegalStateException("Cannot raise a dispute for a cancelled exchange");
        }

        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Dispute reason is required");
        }
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Dispute description is required");
        }
        if (evidenceUrl == null || evidenceUrl.isBlank()) {
            throw new IllegalArgumentException("Supporting evidence URL is required");
        }

        if (disputeRepository.existsByExchange_IdAndStatusIn(
                exchangeId, List.of(DisputeStatus.OPEN, DisputeStatus.APPROVED))) {
            throw new IllegalStateException("An open or approved dispute already exists for this exchange");
        }

        Dispute dispute = new Dispute();
        dispute.setExchange(exchange);
        dispute.setCreatedBy(user);
        dispute.setReason(reason.trim());
        dispute.setDescription(description.trim());
        dispute.setEvidenceUrl(evidenceUrl.trim());
        dispute.setStatus(DisputeStatus.OPEN);
        dispute.setPreviousExchangeStatus(exchange.getStatus().name());

        Dispute saved = disputeRepository.save(dispute);

        Long counterpartyId = userId.equals(buyerId) ? supplierUserId : buyerId;
        notificationService.sendNotification(
                counterpartyId,
                "Dispute raised on Exchange #" + exchangeId,
                "A formal dispute has been raised (" + reason.trim() + ") and is awaiting Network Verifier review.");

        userRoleRepository.findAll().stream()
                .filter(ur -> ur.getRole() == Role.NETWORK_VERIFIER)
                .map(ur -> ur.getUser().getId())
                .distinct()
                .forEach(verifierId -> notificationService.sendNotification(
                        verifierId,
                        "New dispute #" + saved.getId() + " pending review",
                        "Exchange #" + exchangeId + " has a new dispute awaiting verifier review."));

        return saved;
    }

    @Transactional(readOnly = true)
    public List<Dispute> getDisputesForUser(Long userId) {
        return disputeRepository
                .findByExchange_ExchangeRequest_Buyer_IdOrExchange_ExchangeRequest_MaterialListing_Supplier_User_IdOrderByIdDesc(
                        userId, userId);
    }

    @Transactional(readOnly = true)
    public List<Dispute> getAllDisputes() {
        return disputeRepository.findAllByOrderByIdDesc();
    }

    @Transactional
    public Dispute resolveDispute(
            Long verifierId,
            Long disputeId,
            String decisionRaw,
            String notes,
            BigDecimal verifiedQuantity) {

        User verifier = userRepository.findById(verifierId)
                .orElseThrow(() -> new IllegalArgumentException("Verifier not found"));

        boolean isVerifier = userRoleRepository.findByUser_Id(verifierId)
                .stream()
                .anyMatch(ur -> ur.getRole() == Role.NETWORK_VERIFIER);
        if (!isVerifier) {
            throw new AccessDeniedException("Only Network Verifiers can approve or reject disputes");
        }

        Dispute dispute = disputeRepository.findById(disputeId)
                .orElseThrow(() -> new IllegalArgumentException("Dispute not found"));

        if (dispute.getStatus() != DisputeStatus.OPEN) {
            throw new IllegalStateException("Dispute has already been reviewed");
        }

        if (notes == null || notes.isBlank()) {
            throw new IllegalArgumentException("Verifier findings / notes are required");
        }

        if (verifiedQuantity != null && verifiedQuantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Verified quantity must be greater than zero");
        }

        String normalized = decisionRaw == null ? "" : decisionRaw.trim().toUpperCase(Locale.ROOT);
        DisputeStatus targetStatus = switch (normalized) {
            case "APPROVED", "APPROVE", "RESOLVED" -> DisputeStatus.APPROVED;
            case "REJECTED", "REJECT" -> DisputeStatus.REJECTED;
            default -> throw new IllegalArgumentException("Invalid dispute decision. Allowed: APPROVED, REJECTED");
        };

        dispute.setStatus(targetStatus);
        dispute.setVerifier(verifier);
        dispute.setVerifierNotes(notes.trim());
        dispute.setResolvedQuantity(verifiedQuantity);
        dispute.setResolvedAt(LocalDateTime.now());

        Exchange exchange = dispute.getExchange();
        if (targetStatus == DisputeStatus.APPROVED) {
            exchange.setStatus(ExchangeStatus.DISPUTED);
            exchangeRepository.save(exchange);
        }

        Dispute saved = disputeRepository.save(dispute);

        Long buyerId = exchange.getExchangeRequest().getBuyer().getId();
        Long supplierUserId = exchange.getExchangeRequest().getMaterialListing()
                .getSupplier().getUser().getId();
        String decisionLabel = targetStatus == DisputeStatus.APPROVED ? "approved (exchange flagged as DISPUTED)" : "rejected";

        notificationService.sendNotification(
                buyerId,
                "Dispute #" + saved.getId() + " " + targetStatus.name().toLowerCase(Locale.ROOT),
                "Your dispute for Exchange #" + exchange.getId() + " was " + decisionLabel + ".");
        notificationService.sendNotification(
                supplierUserId,
                "Dispute #" + saved.getId() + " " + targetStatus.name().toLowerCase(Locale.ROOT),
                "Dispute #" + saved.getId() + " for Exchange #" + exchange.getId() + " was " + decisionLabel + ".");

        return saved;
    }

    public String uploadEvidence(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Select a dispute evidence image to upload");
        }
        if (file.getSize() > MAX_EVIDENCE_SIZE_BYTES) {
            throw new IllegalArgumentException("Dispute evidence image must be 5 MB or smaller");
        }

        String contentType = file.getContentType();
        String extension = switch (contentType == null ? "" : contentType.toLowerCase(Locale.ROOT)) {
            case "image/jpeg", "image/jpg" -> "jpg";
            case "image/png" -> "png";
            default -> throw new IllegalArgumentException(
                    "Unsupported evidence image type. Allowed formats: JPG, JPEG, and PNG");
        };

        try {
            byte[] bytes = file.getBytes();
            if (!hasValidSignature(bytes, extension)) {
                throw new IllegalArgumentException("Evidence file content does not match its declared image type");
            }

            Files.createDirectories(uploadDirectory);
            String fileName = "dispute-" + UUID.randomUUID() + "." + extension;
            Path destination = uploadDirectory.resolve(fileName).normalize();
            if (!destination.startsWith(uploadDirectory)) {
                throw new IllegalStateException("Invalid evidence storage path");
            }
            file.transferTo(destination);
            return "/api/disputes/evidence/" + fileName;
        } catch (IOException ex) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "Unable to store dispute evidence", ex);
        }
    }

    @Transactional(readOnly = true)
    public Path getEvidencePath(String fileName, Long currentUserId, boolean isStaff) {
        if (fileName == null || !EVIDENCE_FILE_NAME.matcher(fileName).matches()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Evidence not found");
        }

        String evidenceUrl = "/api/disputes/evidence/" + fileName;
        Dispute dispute = disputeRepository.findFirstByEvidenceUrl(evidenceUrl)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Evidence not found"));

        if (!isStaff) {
            Long creatorId = dispute.getCreatedBy() != null ? dispute.getCreatedBy().getId() : null;
            Long buyerId = dispute.getExchange().getExchangeRequest().getBuyer().getId();
            Long supplierUserId = dispute.getExchange().getExchangeRequest().getMaterialListing()
                    .getSupplier().getUser().getId();
            if (!currentUserId.equals(creatorId)
                    && !currentUserId.equals(buyerId)
                    && !currentUserId.equals(supplierUserId)) {
                throw new AccessDeniedException("You are not authorized to view this dispute evidence");
            }
        }

        Path imagePath = uploadDirectory.resolve(fileName).normalize();
        if (!imagePath.startsWith(uploadDirectory) || !Files.isRegularFile(imagePath)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Evidence not found");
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
            default -> false;
        };
    }
}
