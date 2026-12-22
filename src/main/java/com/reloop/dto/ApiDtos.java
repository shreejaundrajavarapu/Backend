package com.reloop.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.reloop.entity.ConditionGrade;
import com.reloop.entity.ExchangeRequestStatus;
import com.reloop.entity.ExchangeStatus;
import com.reloop.entity.GstinVerificationStatus;
import com.reloop.entity.ListingFlagStatus;
import com.reloop.entity.ListingStatus;
import com.reloop.entity.Role;
import com.reloop.entity.VerificationStatus;

public final class ApiDtos {

    private ApiDtos() {}

    public record CurrentUserResponse(
            Long id,
            String name,
            String email,
            Role role,
            List<String> roles,
            Long businessProfileId,
            String organizationName,
            String businessType,
            VerificationStatus verificationStatus,
            String serviceArea,
            String gstin,
            GstinVerificationStatus gstinVerificationStatus,
            String gstinVerificationNotes
    ) {}

    public record BusinessProfileResponse(
            Long id,
            Long userId,
            String userName,
            String userEmail,
            String organizationName,
            String businessType,
            VerificationStatus verificationStatus,
            String serviceArea,
            String verificationNotes,
            Long verifiedById,
            String verifiedByName,
            LocalDateTime verifiedAt,
            LocalDateTime createdAt,
            LocalDateTime updatedAt,
            boolean userActive,
            String gstin,
            GstinVerificationStatus gstinVerificationStatus,
            String gstinVerificationNotes,
            String gstinVerifiedByName,
            LocalDateTime gstinVerifiedAt
    ) {}

    public record MaterialListingResponse(
            Long id,
            Long supplierId,
            Long supplierUserId,
            String supplierOrganizationName,
            String supplierBusinessType,
            VerificationStatus supplierVerificationStatus,
            String supplierServiceArea,
            String category,
            String description,
            String composition,
            String dimensions,
            BigDecimal quantity,
            BigDecimal availableQuantity,
            String unit,
            ConditionGrade conditionGrade,
            String location,
            LocalDate availabilityDate,
            ListingStatus status,
            BigDecimal unitPrice,
            List<String> imageUrls
    ) {}

    public record ExchangeRequestResponse(
            Long id,
            Long listingId,
            String listingCategory,
            String listingUnit,
            String listingLocation,
            BigDecimal listingAvailableQuantity,
            Long supplierProfileId,
            Long supplierUserId,
            String supplierOrganizationName,
            Long buyerId,
            String buyerName,
            String buyerEmail,
            BigDecimal requestedQty,
            String proposedTerms,
            ExchangeRequestStatus status,
            BigDecimal listingUnitPrice,
            BigDecimal totalPrice,
            LocalDateTime respondedAt,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {}

    public record ExchangeNegotiationResponse(
            Long id,
            Long requestId,
            Long proposedById,
            String proposedByName,
            String proposedByEmail,
            BigDecimal proposedQuantity,
            String proposedTerms,
            LocalDateTime createdAt
    ) {}

    public record ExchangeResponse(
            Long id,
            Long requestId,
            Long listingId,
            String listingCategory,
            String listingUnit,
            String listingLocation,
            Long supplierProfileId,
            Long supplierUserId,
            String supplierOrganizationName,
            Long buyerId,
            String buyerName,
            String buyerEmail,
            BigDecimal agreedQty,
            LocalDateTime pickupSlot,
            ExchangeStatus status,
            BigDecimal unitPrice,
            BigDecimal totalPrice,
            LocalDateTime completedAt,
            LocalDateTime cancelledAt,
            LocalDateTime createdAt,
            boolean buyerScheduleConfirmed,
            boolean supplierScheduleConfirmed,
            boolean scheduleLocked,
            Long rescheduleRequestedBy,
            LocalDateTime rescheduleProposedSlot
    ) {}

    public record HandoverProofResponse(
            Long id,
            Long exchangeId,
            BigDecimal supplierQty,
            BigDecimal buyerQty,
            String proofUrl,
            String buyerProofUrl,
            String supplierProofUrl,
            Boolean supplierConfirmed,
            Boolean buyerConfirmed,
            LocalDateTime confirmedAt,
            String discrepancyNotes,
            Long reviewedById,
            String reviewedByName,
            LocalDateTime reviewedAt
    ) {}

    public record ListingFlagResponse(
            Long id,
            Long listingId,
            String listingCategory,
            String listingDescription,
            ListingStatus listingStatus,
            Long reporterId,
            String reporterName,
            String reporterEmail,
            String reason,
            ListingFlagStatus status,
            Long reviewedById,
            String reviewedByName,
            LocalDateTime reviewedAt,
            String resolutionNotes,
            LocalDateTime createdAt
    ) {}

    public record NotificationResponse(
            Long id,
            Long userId,
            String title,
            String message,
            Boolean isRead,
            LocalDateTime createdAt
    ) {}

    public record AdminUserResponse(
            Long id,
            String name,
            String email,
            Role role,
            List<Role> roles,
            String organizationName,
            String businessType,
            String serviceArea,
            VerificationStatus verificationStatus,
            boolean active,
            LocalDateTime createdAt
    ) {}

    public record AdminUserStatusRequest(Boolean active) {}

    public record CreateVerifierRequest(
            String name,
            String email,
            String password
    ) {}

    public record GstinVerificationRequest(
            GstinVerificationStatus status,
            String notes
    ) {}

    public record ListingImagesResponse(List<String> imageUrls) {}

    public record DisputeCreateRequest(
            String reason,
            String description,
            String evidenceUrl
    ) {}

    public record DisputeResolutionRequest(
            String decision,
            String resolutionNotes,
            BigDecimal verifiedQuantity
    ) {}

    public record DisputeResponse(
            Long id,
            Long exchangeId,
            String materialName,
            String unit,
            BigDecimal agreedQty,
            BigDecimal unitPrice,
            BigDecimal totalPrice,
            BigDecimal buyerConfirmedQty,
            BigDecimal supplierConfirmedQty,
            Long createdById,
            String createdByName,
            String createdByRole,
            String against,
            String reason,
            String description,
            String evidenceUrl,
            String status,
            String previousExchangeStatus,
            String exchangeStatus,
            Long verifierId,
            String verifierName,
            String verifierNotes,
            BigDecimal resolvedQuantity,
            LocalDateTime createdAt,
            LocalDateTime resolvedAt
    ) {}
}
