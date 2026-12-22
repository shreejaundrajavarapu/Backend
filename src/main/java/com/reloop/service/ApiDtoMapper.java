package com.reloop.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.reloop.dto.ApiDtos.BusinessProfileResponse;
import com.reloop.dto.ApiDtos.CurrentUserResponse;
import com.reloop.dto.ApiDtos.DisputeResponse;
import com.reloop.dto.ApiDtos.ExchangeNegotiationResponse;
import com.reloop.dto.ApiDtos.ExchangeRequestResponse;
import com.reloop.dto.ApiDtos.ExchangeResponse;
import com.reloop.dto.ApiDtos.HandoverProofResponse;
import com.reloop.dto.ApiDtos.ListingFlagResponse;
import com.reloop.dto.ApiDtos.MaterialListingResponse;
import com.reloop.dto.ApiDtos.NotificationResponse;
import com.reloop.entity.BusinessProfile;
import com.reloop.entity.Dispute;
import com.reloop.entity.Exchange;
import com.reloop.entity.ExchangeNegotiation;
import com.reloop.entity.ExchangeRequest;
import com.reloop.entity.HandoverProof;
import com.reloop.entity.ListingFlag;
import com.reloop.entity.ListingImage;
import com.reloop.entity.MaterialListing;
import com.reloop.entity.Notification;
import com.reloop.entity.Role;
import com.reloop.entity.User;
import com.reloop.repository.BusinessProfileRepository;
import com.reloop.repository.HandoverProofRepository;
import com.reloop.repository.ListingImageRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class ApiDtoMapper {

    private final BusinessProfileRepository businessProfileRepository;
    private final ListingImageRepository listingImageRepository;
    private final HandoverProofRepository handoverProofRepository;

    @Transactional(readOnly = true)
    public CurrentUserResponse toCurrentUser(User user) {
        List<Role> roleEnums = user.getUserRoles().stream()
                .map(ur -> ur.getRole())
                .toList();
        Role primaryRole = roleEnums.isEmpty() ? null : roleEnums.get(0);
        List<String> authorities = roleEnums.stream()
                .map(r -> "ROLE_" + r.name())
                .toList();

        Optional<BusinessProfile> profileOpt = businessProfileRepository.findByUser_Id(user.getId());
        BusinessProfile profile = profileOpt.orElse(null);

        return new CurrentUserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                primaryRole,
                authorities,
                profile != null ? profile.getId() : null,
                profile != null ? profile.getOrganizationName() : null,
                profile != null ? profile.getBusinessType() : null,
                profile != null ? profile.getVerificationStatus() : null,
                profile != null ? profile.getServiceArea() : null,
                profile != null ? profile.getGstin() : null,
                profile != null ? profile.getGstinVerificationStatus() : null,
                profile != null ? profile.getGstinVerificationNotes() : null
        );
    }

    @Transactional(readOnly = true)
    public BusinessProfileResponse toBusinessProfile(BusinessProfile profile) {
        User user = profile.getUser();
        User verifiedBy = profile.getVerifiedBy();
        User gstinVerifiedBy = profile.getGstinVerifiedBy();

        return new BusinessProfileResponse(
                profile.getId(),
                user != null ? user.getId() : null,
                user != null ? user.getName() : null,
                user != null ? user.getEmail() : null,
                profile.getOrganizationName(),
                profile.getBusinessType(),
                profile.getVerificationStatus(),
                profile.getServiceArea(),
                profile.getVerificationNotes(),
                verifiedBy != null ? verifiedBy.getId() : null,
                verifiedBy != null ? verifiedBy.getName() : null,
                profile.getVerifiedAt(),
                profile.getCreatedAt(),
                profile.getUpdatedAt(),
                user != null && user.isActive(),
                profile.getGstin(),
                profile.getGstinVerificationStatus(),
                profile.getGstinVerificationNotes(),
                gstinVerifiedBy != null ? gstinVerifiedBy.getName() : null,
                profile.getGstinVerifiedAt()
        );
    }

    @Transactional(readOnly = true)
    public MaterialListingResponse toMaterialListing(MaterialListing listing) {
        BusinessProfile supplier = listing.getSupplier();
        User supplierUser = supplier != null ? supplier.getUser() : null;
        List<String> imageUrls = listingImageRepository.findByMaterialListing_Id(listing.getId())
                .stream()
                .map(ListingImage::getFileUrl)
                .toList();

        return new MaterialListingResponse(
                listing.getId(),
                supplier != null ? supplier.getId() : null,
                supplierUser != null ? supplierUser.getId() : null,
                supplier != null ? supplier.getOrganizationName() : null,
                supplier != null ? supplier.getBusinessType() : null,
                supplier != null ? supplier.getVerificationStatus() : null,
                supplier != null ? supplier.getServiceArea() : null,
                listing.getCategory(),
                listing.getDescription(),
                listing.getComposition(),
                listing.getDimensions(),
                listing.getQuantity(),
                listing.getAvailableQuantity(),
                listing.getUnit(),
                listing.getConditionGrade(),
                listing.getLocation(),
                listing.getAvailabilityDate(),
                listing.getStatus(),
                listing.getUnitPrice(),
                imageUrls
        );
    }

    @Transactional(readOnly = true)
    public ExchangeRequestResponse toExchangeRequest(ExchangeRequest request) {
        MaterialListing listing = request.getMaterialListing();
        BusinessProfile supplier = listing != null ? listing.getSupplier() : null;
        User supplierUser = supplier != null ? supplier.getUser() : null;
        User buyer = request.getBuyer();

        BigDecimal unitPrice = listing != null ? listing.getUnitPrice() : null;
        BigDecimal totalPrice = (unitPrice != null && request.getRequestedQty() != null)
                ? unitPrice.multiply(request.getRequestedQty())
                : null;

        return new ExchangeRequestResponse(
                request.getId(),
                listing != null ? listing.getId() : null,
                listing != null ? listing.getCategory() : null,
                listing != null ? listing.getUnit() : null,
                listing != null ? listing.getLocation() : null,
                listing != null ? listing.getAvailableQuantity() : null,
                supplier != null ? supplier.getId() : null,
                supplierUser != null ? supplierUser.getId() : null,
                supplier != null ? supplier.getOrganizationName() : null,
                buyer != null ? buyer.getId() : null,
                buyer != null ? buyer.getName() : null,
                buyer != null ? buyer.getEmail() : null,
                request.getRequestedQty(),
                request.getProposedTerms(),
                request.getStatus(),
                unitPrice,
                totalPrice,
                request.getRespondedAt(),
                request.getCreatedAt(),
                request.getUpdatedAt()
        );
    }

    @Transactional(readOnly = true)
    public ExchangeNegotiationResponse toNegotiation(ExchangeNegotiation negotiation) {
        User proposer = negotiation.getProposedBy();
        ExchangeRequest request = negotiation.getExchangeRequest();

        return new ExchangeNegotiationResponse(
                negotiation.getId(),
                request != null ? request.getId() : null,
                proposer != null ? proposer.getId() : null,
                proposer != null ? proposer.getName() : null,
                proposer != null ? proposer.getEmail() : null,
                negotiation.getProposedQuantity(),
                negotiation.getProposedTerms(),
                negotiation.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public ExchangeResponse toExchange(Exchange exchange) {
        ExchangeRequest request = exchange.getExchangeRequest();
        MaterialListing listing = request != null ? request.getMaterialListing() : null;
        BusinessProfile supplier = listing != null ? listing.getSupplier() : null;
        User supplierUser = supplier != null ? supplier.getUser() : null;
        User buyer = request != null ? request.getBuyer() : null;

        BigDecimal unitPrice = listing != null ? listing.getUnitPrice() : null;
        BigDecimal totalPrice = (unitPrice != null && exchange.getAgreedQty() != null)
                ? unitPrice.multiply(exchange.getAgreedQty())
                : null;

        return new ExchangeResponse(
                exchange.getId(),
                request != null ? request.getId() : null,
                listing != null ? listing.getId() : null,
                listing != null ? listing.getCategory() : null,
                listing != null ? listing.getUnit() : null,
                listing != null ? listing.getLocation() : null,
                supplier != null ? supplier.getId() : null,
                supplierUser != null ? supplierUser.getId() : null,
                supplier != null ? supplier.getOrganizationName() : null,
                buyer != null ? buyer.getId() : null,
                buyer != null ? buyer.getName() : null,
                buyer != null ? buyer.getEmail() : null,
                exchange.getAgreedQty(),
                exchange.getPickupSlot(),
                exchange.getStatus(),
                unitPrice,
                totalPrice,
                exchange.getCompletedAt(),
                exchange.getCancelledAt(),
                exchange.getCreatedAt(),
                exchange.isBuyerScheduleConfirmed(),
                exchange.isSupplierScheduleConfirmed(),
                exchange.isScheduleLocked(),
                exchange.getRescheduleRequestedBy(),
                exchange.getRescheduleProposedSlot()
        );
    }

    @Transactional(readOnly = true)
    public HandoverProofResponse toHandoverProof(HandoverProof proof) {
        Exchange exchange = proof.getExchange();
        User reviewer = proof.getReviewedBy();

        return new HandoverProofResponse(
                proof.getId(),
                exchange != null ? exchange.getId() : null,
                proof.getSupplierQty(),
                proof.getBuyerQty(),
                proof.getProofUrl(),
                proof.getBuyerProofUrl(),
                proof.getSupplierProofUrl(),
                proof.getSupplierConfirmed(),
                proof.getBuyerConfirmed(),
                proof.getConfirmedAt(),
                proof.getDiscrepancyNotes(),
                reviewer != null ? reviewer.getId() : null,
                reviewer != null ? reviewer.getName() : null,
                proof.getReviewedAt()
        );
    }

    @Transactional(readOnly = true)
    public ListingFlagResponse toListingFlag(ListingFlag flag) {
        MaterialListing listing = flag.getMaterialListing();
        User reporter = flag.getReporter();
        User reviewer = flag.getReviewedBy();

        return new ListingFlagResponse(
                flag.getId(),
                listing != null ? listing.getId() : null,
                listing != null ? listing.getCategory() : null,
                listing != null ? listing.getDescription() : null,
                listing != null ? listing.getStatus() : null,
                reporter != null ? reporter.getId() : null,
                reporter != null ? reporter.getName() : null,
                reporter != null ? reporter.getEmail() : null,
                flag.getReason(),
                flag.getStatus(),
                reviewer != null ? reviewer.getId() : null,
                reviewer != null ? reviewer.getName() : null,
                flag.getReviewedAt(),
                flag.getResolutionNotes(),
                flag.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public NotificationResponse toNotification(Notification notification) {
        User user = notification.getUser();

        return new NotificationResponse(
                notification.getId(),
                user != null ? user.getId() : null,
                notification.getTitle(),
                notification.getMessage(),
                notification.getIsRead(),
                notification.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public DisputeResponse toDispute(Dispute dispute) {
        Exchange exchange = dispute.getExchange();
        ExchangeRequest request = exchange != null ? exchange.getExchangeRequest() : null;
        MaterialListing listing = request != null ? request.getMaterialListing() : null;
        BusinessProfile supplier = listing != null ? listing.getSupplier() : null;
        User createdBy = dispute.getCreatedBy();
        User verifier = dispute.getVerifier();
        HandoverProof proof = exchange != null
                ? handoverProofRepository.findByExchange_Id(exchange.getId()).orElse(null)
                : null;

        BigDecimal unitPrice = listing != null ? listing.getUnitPrice() : null;
        BigDecimal agreedQty = exchange != null ? exchange.getAgreedQty() : null;
        BigDecimal totalPrice = (unitPrice != null && agreedQty != null)
                ? unitPrice.multiply(agreedQty)
                : null;

        String createdByRole = createdBy != null
                ? createdBy.getUserRoles().stream()
                        .map(ur -> ur.getRole().name())
                        .findFirst()
                        .orElse(null)
                : null;

        String against = supplier != null ? supplier.getOrganizationName() : null;

        return new DisputeResponse(
                dispute.getId(),
                exchange != null ? exchange.getId() : null,
                listing != null ? listing.getCategory() : null,
                listing != null ? listing.getUnit() : null,
                agreedQty,
                unitPrice,
                totalPrice,
                proof != null ? proof.getBuyerQty() : null,
                proof != null ? proof.getSupplierQty() : null,
                createdBy != null ? createdBy.getId() : null,
                createdBy != null ? createdBy.getName() : null,
                createdByRole,
                against,
                dispute.getReason(),
                dispute.getDescription(),
                dispute.getEvidenceUrl(),
                dispute.getStatus().name(),
                dispute.getPreviousExchangeStatus(),
                exchange != null && exchange.getStatus() != null ? exchange.getStatus().name() : null,
                verifier != null ? verifier.getId() : null,
                verifier != null ? verifier.getName() : null,
                dispute.getVerifierNotes(),
                dispute.getResolvedQuantity(),
                dispute.getCreatedAt(),
                dispute.getResolvedAt()
        );
    }
}
