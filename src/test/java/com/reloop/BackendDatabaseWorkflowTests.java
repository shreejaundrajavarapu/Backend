package com.reloop;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;

import com.reloop.dto.ApiDtos.AdminUserResponse;
import com.reloop.dto.ApiDtos.CreateVerifierRequest;
import com.reloop.dto.UserRegistrationRequest;
import com.reloop.entity.BusinessProfile;
import com.reloop.entity.ConditionGrade;
import com.reloop.entity.DisputeStatus;
import com.reloop.entity.Exchange;
import com.reloop.entity.ExchangeRequest;
import com.reloop.entity.ExchangeRequestStatus;
import com.reloop.entity.ExchangeStatus;
import com.reloop.entity.GstinVerificationStatus;
import com.reloop.entity.ListingFlagStatus;
import com.reloop.entity.ListingImage;
import com.reloop.entity.ListingStatus;
import com.reloop.entity.MaterialListing;
import com.reloop.entity.Role;
import com.reloop.entity.User;
import com.reloop.entity.UserRole;
import com.reloop.entity.VerificationAction;
import com.reloop.entity.VerificationStatus;
import com.reloop.repository.BusinessProfileRepository;
import com.reloop.repository.DisputeRepository;
import com.reloop.repository.ExchangeRepository;
import com.reloop.repository.ExchangeRequestRepository;
import com.reloop.repository.ListingImageRepository;
import com.reloop.repository.MaterialListingRepository;
import com.reloop.repository.NotificationRepository;
import com.reloop.repository.UserRepository;
import com.reloop.repository.UserRoleRepository;
import com.reloop.service.AdminUserService;
import com.reloop.service.ApiDtoMapper;
import com.reloop.service.BusinessProfileService;
import com.reloop.service.CustomUserDetailsService;
import com.reloop.service.DisputeService;
import com.reloop.service.ExchangeNegotiationService;
import com.reloop.service.ExchangeRequestService;
import com.reloop.service.ExchangeService;
import com.reloop.service.HandoverProofService;
import com.reloop.service.ListingFlagService;
import com.reloop.service.ListingImageService;
import com.reloop.service.MaterialListingService;
import com.reloop.service.NotificationService;
import com.reloop.service.UserService;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootTest
@Transactional
class BackendDatabaseWorkflowTests {

    private static final Path UPLOAD_DIRECTORY = Path.of(
            System.getProperty("java.io.tmpdir"),
            "reloop-upload-tests-" + UUID.randomUUID());

    @Autowired private UserRepository userRepository;
    @Autowired private UserRoleRepository userRoleRepository;
    @Autowired private BusinessProfileRepository businessProfileRepository;
    @Autowired private MaterialListingRepository materialListingRepository;
    @Autowired private ListingImageRepository listingImageRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private ExchangeRequestRepository exchangeRequestRepository;
    @Autowired private ExchangeRepository exchangeRepository;
    @Autowired private DisputeRepository disputeRepository;
    @Autowired private NotificationService notificationService;
    @Autowired private AdminUserService adminUserService;
    @Autowired private CustomUserDetailsService userDetailsService;
    @Autowired private ListingImageService listingImageService;
    @Autowired private MaterialListingService materialListingService;
    @Autowired private DisputeService disputeService;
    @Autowired private ListingFlagService listingFlagService;
    @Autowired private BusinessProfileService businessProfileService;
    @Autowired private ExchangeService exchangeService;
    @Autowired private ExchangeRequestService exchangeRequestService;
    @Autowired private ExchangeNegotiationService exchangeNegotiationService;
    @Autowired private HandoverProofService handoverProofService;
    @Autowired private UserService userService;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private ApiDtoMapper apiDtoMapper;

    @DynamicPropertySource
    static void uploadDirectory(DynamicPropertyRegistry registry) {
        registry.add("app.upload-dir", UPLOAD_DIRECTORY::toString);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @AfterAll
    static void cleanUploadDirectory() throws IOException {
        if (Files.exists(UPLOAD_DIRECTORY)) {
            try (var paths = Files.walk(UPLOAD_DIRECTORY)) {
                paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                    try {
                        Files.deleteIfExists(path);
                    } catch (IOException exception) {
                        throw new UncheckedIOException(exception);
                    }
                });
            }
        }
    }

    @Test
    void persistsNotificationsAndPreventsCrossUserReadChanges() {
        User owner = createUser(Role.BUYER);
        User otherUser = createUser(Role.SUPPLIER);

        var saved = notificationService.sendNotification(
                owner.getId(), "Request update", "A request was updated.");
        assertThat(notificationRepository.findById(saved.getId())).isPresent();
        assertThat(notificationService.getUserNotifications(owner.getId()))
                .extracting(notification -> notification.getId())
                .containsExactly(saved.getId());

        notificationService.markAsRead(saved.getId(), owner.getId());
        assertThat(notificationRepository.findById(saved.getId()).orElseThrow().getIsRead())
                .isTrue();
        assertThatThrownBy(() ->
                notificationService.markAsRead(saved.getId(), otherUser.getId()))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void adminDirectoryFiltersActualRolesAndPersistsAccountStatus() {
        User supplier = createUser(Role.SUPPLIER);
        createProfile(supplier);
        User verifier = createUser(Role.NETWORK_VERIFIER);
        User buyer = createUser(Role.BUYER);
        User admin = createUser(Role.ADMIN);

        List<AdminUserResponse> managedUsers = adminUserService.getManagedUsers();
        assertThat(managedUsers).extracting(AdminUserResponse::id)
                .contains(supplier.getId(), verifier.getId())
                .doesNotContain(buyer.getId(), admin.getId());

        AdminUserResponse deactivated =
                adminUserService.setUserActive(verifier.getId(), false);
        assertThat(deactivated.active()).isFalse();
        assertThat(userRepository.findById(verifier.getId()).orElseThrow().isActive()).isFalse();
        assertThat(userDetailsService.loadUserByUsername(verifier.getEmail()).isEnabled()).isFalse();
        assertThatThrownBy(() -> adminUserService.setUserActive(buyer.getId(), false))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Only Supplier and Network Verifier");
    }

    @Test
    void uploadsImageToOwnedListingAndPersistsItsListingRelation() {
        User supplier = createUser(Role.SUPPLIER);
        BusinessProfile profile = createProfile(supplier);
        MaterialListing listing = createListing(profile);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        supplier.getEmail(),
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_SUPPLIER"))));

        byte[] pngHeader = {
                (byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a
        };
        MockMultipartFile file =
                new MockMultipartFile("files", "material.png", "image/png", pngHeader);

        List<String> imageUrls = listingImageService.uploadImages(
                listing.getId(), List.of(file));
        assertThat(imageUrls).hasSize(1);

        ListingImage storedImage = listingImageRepository
                .findByMaterialListing_Id(listing.getId())
                .get(0);
        assertThat(storedImage.getFileUrl()).isEqualTo(imageUrls.get(0));
        String fileName = imageUrls.get(0).substring(
                imageUrls.get(0).lastIndexOf('/') + 1);
        assertThat(Files.isRegularFile(listingImageService.getImagePath(fileName))).isTrue();
    }

    @Test
    void rejectsUnsupportedAndOversizedImages() {
        User supplier = createUser(Role.SUPPLIER);
        MaterialListing listing = createListing(createProfile(supplier));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        supplier.getEmail(),
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_SUPPLIER"))));

        assertThatThrownBy(() -> listingImageService.uploadImages(
                listing.getId(),
                List.of(new MockMultipartFile(
                        "files", "not-image.txt", "text/plain", new byte[] { 1 }))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unsupported image type");

        byte[] tooLarge = new byte[5 * 1024 * 1024 + 1];
        assertThatThrownBy(() -> listingImageService.uploadImages(
                listing.getId(),
                List.of(new MockMultipartFile(
                        "files", "large.png", "image/png", tooLarge))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("5 MB");
    }

    @Test
    void enforcesPositiveUnitPriceAndQuantityAndMapsPricing() {
        User supplier = createUser(Role.SUPPLIER);
        BusinessProfile profile = createProfile(supplier);
        profile.setVerificationStatus(VerificationStatus.VERIFIED);
        businessProfileRepository.saveAndFlush(profile);

        MaterialListing valid = new MaterialListing();
        valid.setCategory("METAL");
        valid.setDescription("Steel sheets");
        valid.setQuantity(new BigDecimal("10.50"));
        valid.setUnitPrice(new BigDecimal("45.75"));
        valid.setUnit("KG");
        valid.setConditionGrade(ConditionGrade.EXCELLENT);
        valid.setLocation("Chennai");

        MaterialListing saved = materialListingService.createListing(valid, supplier.getId());
        assertThat(saved.getUnitPrice()).isEqualByComparingTo("45.75");
        assertThat(apiDtoMapper.toMaterialListing(saved).unitPrice()).isEqualByComparingTo("45.75");

        for (BigDecimal badPrice : new BigDecimal[] { null, BigDecimal.ZERO, new BigDecimal("-5.00") }) {
            MaterialListing invalidPrice = new MaterialListing();
            invalidPrice.setCategory("METAL");
            invalidPrice.setQuantity(BigDecimal.TEN);
            invalidPrice.setUnitPrice(badPrice);
            invalidPrice.setUnit("KG");
            invalidPrice.setConditionGrade(ConditionGrade.GOOD);
            assertThatThrownBy(() -> materialListingService.createListing(invalidPrice, supplier.getId()))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Unit price");
        }

        for (BigDecimal badQty : new BigDecimal[] { null, BigDecimal.ZERO, new BigDecimal("-2.00") }) {
            MaterialListing invalidQty = new MaterialListing();
            invalidQty.setCategory("METAL");
            invalidQty.setQuantity(badQty);
            invalidQty.setUnitPrice(BigDecimal.TEN);
            invalidQty.setUnit("KG");
            invalidQty.setConditionGrade(ConditionGrade.GOOD);
            assertThatThrownBy(() -> materialListingService.createListing(invalidQty, supplier.getId()))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Quantity");
        }
    }

    @Test
    void buyerRaisesDisputeAndVerifierApprovesOrRejectsWithExchangeFlag() {
        User supplier = createUser(Role.SUPPLIER);
        User buyer = createUser(Role.BUYER);
        User outsider = createUser(Role.BUYER);
        User verifier = createUser(Role.NETWORK_VERIFIER);

        BusinessProfile profile = createProfile(supplier);
        MaterialListing listing = createListing(profile);
        listing.setUnitPrice(new BigDecimal("100.00"));
        materialListingRepository.saveAndFlush(listing);

        ExchangeRequest req1 = new ExchangeRequest();
        req1.setMaterialListing(listing);
        req1.setBuyer(buyer);
        req1.setRequestedQty(new BigDecimal("3.00"));
        req1.setProposedTerms("Dock pickup");
        req1.setStatus(ExchangeRequestStatus.ACCEPTED);
        exchangeRequestRepository.saveAndFlush(req1);

        Exchange ex1 = new Exchange();
        ex1.setExchangeRequest(req1);
        ex1.setAgreedQty(new BigDecimal("3.00"));
        ex1.setStatus(ExchangeStatus.SCHEDULED);
        exchangeRepository.saveAndFlush(ex1);

        // Unauthorized user cannot raise dispute
        assertThatThrownBy(() -> disputeService.createDispute(
                outsider.getId(), ex1.getId(), "Quantity Mismatch", "Short delivery", "https://example.com/ev.jpg"))
                .isInstanceOf(AccessDeniedException.class);

        // Eligible buyer raises dispute
        var dispute1 = disputeService.createDispute(
                buyer.getId(), ex1.getId(), "Quantity Mismatch", "Only 2 KG delivered", "https://example.com/ev.jpg");
        assertThat(dispute1.getStatus()).isEqualTo(DisputeStatus.OPEN);
        assertThat(disputeRepository.findById(dispute1.getId())).isPresent();

        // Duplicate open dispute rejected
        assertThatThrownBy(() -> disputeService.createDispute(
                buyer.getId(), ex1.getId(), "Quality Issue", "Duplicate", "https://example.com/ev2.jpg"))
                .isInstanceOf(IllegalStateException.class);

        // Non-verifier cannot approve
        assertThatThrownBy(() -> disputeService.resolveDispute(
                buyer.getId(), dispute1.getId(), "APPROVED", "Self approve", null))
                .isInstanceOf(AccessDeniedException.class);

        // Verifier approves -> flags exchange as DISPUTED
        var approved = disputeService.resolveDispute(
                verifier.getId(), dispute1.getId(), "APPROVED", "Verified short delivery", new BigDecimal("2.00"));
        assertThat(approved.getStatus()).isEqualTo(DisputeStatus.APPROVED);
        assertThat(exchangeRepository.findById(ex1.getId()).orElseThrow().getStatus())
                .isEqualTo(ExchangeStatus.DISPUTED);

        // Invalid status transition rejected
        assertThatThrownBy(() -> disputeService.resolveDispute(
                verifier.getId(), dispute1.getId(), "REJECTED", "Cannot re-review", null))
                .isInstanceOf(IllegalStateException.class);

        // Second exchange: verifier rejects -> exchange keeps original status
        ExchangeRequest req2 = new ExchangeRequest();
        req2.setMaterialListing(listing);
        req2.setBuyer(buyer);
        req2.setRequestedQty(new BigDecimal("2.00"));
        req2.setProposedTerms("Standard pickup");
        req2.setStatus(ExchangeRequestStatus.ACCEPTED);
        exchangeRequestRepository.saveAndFlush(req2);

        Exchange ex2 = new Exchange();
        ex2.setExchangeRequest(req2);
        ex2.setAgreedQty(new BigDecimal("2.00"));
        ex2.setStatus(ExchangeStatus.SCHEDULED);
        exchangeRepository.saveAndFlush(ex2);

        var dispute2 = disputeService.createDispute(
                buyer.getId(), ex2.getId(), "Packaging Issue", "Minor dent", "https://example.com/ev3.jpg");
        var rejected = disputeService.resolveDispute(
                verifier.getId(), dispute2.getId(), "REJECTED", "Within tolerance", null);
        assertThat(rejected.getStatus()).isEqualTo(DisputeStatus.REJECTED);
        assertThat(exchangeRepository.findById(ex2.getId()).orElseThrow().getStatus())
                .isEqualTo(ExchangeStatus.SCHEDULED);
    }

    @Test
    void restrictsListingReportsToBuyersAndPreventsDuplicates() {
        User supplier = createUser(Role.SUPPLIER);
        User buyer = createUser(Role.BUYER);
        MaterialListing listing = createListing(createProfile(supplier));

        assertThatThrownBy(() -> listingFlagService.reportListing(
                supplier.getId(), listing.getId(), "Self report"))
                .isInstanceOf(AccessDeniedException.class);

        var flag = listingFlagService.reportListing(
                buyer.getId(), listing.getId(), "Inaccurate material specifications or quantity");
        assertThat(flag.getStatus()).isEqualTo(ListingFlagStatus.PENDING);

        assertThatThrownBy(() -> listingFlagService.reportListing(
                buyer.getId(), listing.getId(), "Duplicate report"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void adminCreatesVerifierWithHashedPasswordAndReviewsSupplierProfile() {
        User admin = createUser(Role.ADMIN);
        User supplier = createUser(Role.SUPPLIER);
        BusinessProfile profile = createProfile(supplier);

        String verifierEmail = "verifier-" + UUID.randomUUID() + "@reloop.test";
        AdminUserResponse created = adminUserService.createVerifier(
                new CreateVerifierRequest("Priya Verifier", verifierEmail, "VerifierPass123!"));
        assertThat(created.role()).isEqualTo(Role.NETWORK_VERIFIER);

        User persistedVerifier = userRepository.findByEmail(verifierEmail).orElseThrow();
        assertThat(persistedVerifier.getPasswordHash()).isNotEqualTo("VerifierPass123!");
        assertThat(passwordEncoder.matches("VerifierPass123!", persistedVerifier.getPasswordHash())).isTrue();
        assertThat(userDetailsService.loadUserByUsername(verifierEmail).isEnabled()).isTrue();

        assertThatThrownBy(() -> adminUserService.createVerifier(
                new CreateVerifierRequest("Dup", verifierEmail, "VerifierPass123!")))
                .isInstanceOf(IllegalStateException.class);

        BusinessProfile approved = businessProfileService.reviewSupplier(
                admin.getId(), profile.getId(), VerificationAction.APPROVED, "Verified GST");
        assertThat(approved.getVerificationStatus()).isEqualTo(VerificationStatus.VERIFIED);
    }

    @Test
    void uploadsDisputeEvidenceAndRestrictsAccessToParticipantsAndStaff() {
        User supplier = createUser(Role.SUPPLIER);
        User buyer = createUser(Role.BUYER);
        User outsider = createUser(Role.BUYER);
        User verifier = createUser(Role.NETWORK_VERIFIER);

        MaterialListing listing = createListing(createProfile(supplier));
        ExchangeRequest req = new ExchangeRequest();
        req.setMaterialListing(listing);
        req.setBuyer(buyer);
        req.setRequestedQty(new BigDecimal("1.00"));
        req.setProposedTerms("Standard pickup");
        req.setStatus(ExchangeRequestStatus.ACCEPTED);
        exchangeRequestRepository.saveAndFlush(req);

        Exchange exchange = new Exchange();
        exchange.setExchangeRequest(req);
        exchange.setAgreedQty(new BigDecimal("1.00"));
        exchange.setStatus(ExchangeStatus.SCHEDULED);
        exchangeRepository.saveAndFlush(exchange);

        assertThatThrownBy(() -> disputeService.uploadEvidence(
                new MockMultipartFile("file", "bad.txt", "text/plain", new byte[] { 1 })))
                .isInstanceOf(IllegalArgumentException.class);

        byte[] pngHeader = { (byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a };
        String evidenceUrl = disputeService.uploadEvidence(
                new MockMultipartFile("file", "proof.png", "image/png", pngHeader));
        assertThat(evidenceUrl).startsWith("/api/disputes/evidence/dispute-");

        disputeService.createDispute(
                buyer.getId(), exchange.getId(), "HANDOVER_QUANTITY_MISMATCH", "Shortage", evidenceUrl);
        String fileName = evidenceUrl.substring(evidenceUrl.lastIndexOf('/') + 1);

        assertThat(Files.isRegularFile(disputeService.getEvidencePath(fileName, buyer.getId(), false))).isTrue();
        assertThat(Files.isRegularFile(disputeService.getEvidencePath(fileName, supplier.getId(), false))).isTrue();
        assertThat(Files.isRegularFile(disputeService.getEvidencePath(fileName, verifier.getId(), true))).isTrue();

        assertThatThrownBy(() -> disputeService.getEvidencePath(fileName, outsider.getId(), false))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void registersSupplierWithGstinAndAdminVerifiesValidAndInvalid() {
        User admin = createUser(Role.ADMIN);
        User buyer = createUser(Role.BUYER);

        UserRegistrationRequest badGstin = new UserRegistrationRequest();
        badGstin.setName("Bad Gstin Supplier");
        badGstin.setEmail("bad-" + UUID.randomUUID() + "@reloop.test");
        badGstin.setOtp("123456");
        badGstin.setPassword("Password123!");
        badGstin.setRole(Role.SUPPLIER);
        badGstin.setOrganizationName("Bad GSTIN Org");
        badGstin.setGstin("INVALID");
        assertThatThrownBy(() -> userService.registerUser(badGstin))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("GSTIN");

        String supplierEmail = "gstin-" + UUID.randomUUID() + "@reloop.test";
        UserRegistrationRequest validReq = new UserRegistrationRequest();
        validReq.setName("Valid Gstin Supplier");
        validReq.setEmail(supplierEmail);
        validReq.setOtp("123456");
        validReq.setPassword("Password123!");
        validReq.setRole(Role.SUPPLIER);
        validReq.setOrganizationName("Valid Steel Co");
        validReq.setServiceArea("Chennai");
        validReq.setGstin("27AABCU9603R1ZM");
        var registered = userService.registerUser(validReq);

        BusinessProfile profile = businessProfileRepository.findByUser_Id(registered.getId()).orElseThrow();
        assertThat(profile.getGstin()).isEqualTo("27AABCU9603R1ZM");
        assertThat(profile.getGstinVerificationStatus()).isEqualTo(GstinVerificationStatus.PENDING);

        // Non-admin cannot verify GSTIN
        assertThatThrownBy(() -> businessProfileService.verifyGstin(
                buyer.getId(), profile.getId(), GstinVerificationStatus.VALID, "Fake"))
                .isInstanceOf(AccessDeniedException.class);

        // INVALID requires a reason
        assertThatThrownBy(() -> businessProfileService.verifyGstin(
                admin.getId(), profile.getId(), GstinVerificationStatus.INVALID, " "))
                .isInstanceOf(IllegalArgumentException.class);

        BusinessProfile markedValid = businessProfileService.verifyGstin(
                admin.getId(), profile.getId(), GstinVerificationStatus.VALID, "Admin verified");
        assertThat(markedValid.getGstinVerificationStatus()).isEqualTo(GstinVerificationStatus.VALID);
        assertThat(markedValid.getGstinVerifiedBy().getId()).isEqualTo(admin.getId());

        BusinessProfile markedInvalid = businessProfileService.verifyGstin(
                admin.getId(), profile.getId(), GstinVerificationStatus.INVALID, "Mismatch with invoice");
        assertThat(markedInvalid.getGstinVerificationStatus()).isEqualTo(GstinVerificationStatus.INVALID);
        assertThat(markedInvalid.getGstinVerificationNotes()).isEqualTo("Mismatch with invoice");
    }

    @Test
    void locksConfirmedCollectionDateAndSupportsControlledRescheduleAndHandoverPhotos() {
        User supplier = createUser(Role.SUPPLIER);
        User buyer = createUser(Role.BUYER);
        User outsider = createUser(Role.BUYER);
        MaterialListing listing = createListing(createProfile(supplier));

        ExchangeRequest req = new ExchangeRequest();
        req.setMaterialListing(listing);
        req.setBuyer(buyer);
        req.setRequestedQty(new BigDecimal("1.00"));
        req.setProposedTerms("Dock pickup");
        req.setStatus(ExchangeRequestStatus.PENDING);
        exchangeRequestRepository.saveAndFlush(req);

        // Supplier submits counter-offer and Buyer accepts
        exchangeNegotiationService.createNegotiation(
                supplier.getId(), req.getId(), new BigDecimal("1.00"), "Revised dock terms");
        ExchangeRequest accepted = exchangeRequestService.respondToRequest(buyer.getId(), req.getId(), "ACCEPT");
        assertThat(accepted.getStatus()).isEqualTo(ExchangeRequestStatus.ACCEPTED);

        Exchange exchange = exchangeService.createExchange(supplier.getId(), req.getId());
        var slot1 = java.time.LocalDateTime.now().plusDays(3);
        exchange = exchangeService.scheduleExchange(supplier.getId(), exchange.getId(), slot1);
        assertThat(exchange.isScheduleLocked()).isFalse();

        // Buyer confirms same date -> locks schedule
        exchange = exchangeService.confirmSchedule(buyer.getId(), exchange.getId());
        assertThat(exchange.isScheduleLocked()).isTrue();

        // Direct schedule modification is rejected once locked
        Long lockedId = exchange.getId();
        assertThatThrownBy(() -> exchangeService.scheduleExchange(
                buyer.getId(), lockedId, java.time.LocalDateTime.now().plusDays(5)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("locked");

        // Controlled reschedule: buyer proposes, supplier approves
        var slot2 = java.time.LocalDateTime.now().plusDays(6);
        exchange = exchangeService.requestReschedule(buyer.getId(), lockedId, slot2);
        assertThatThrownBy(() -> exchangeService.approveReschedule(buyer.getId(), lockedId))
                .isInstanceOf(IllegalStateException.class);
        exchange = exchangeService.approveReschedule(supplier.getId(), lockedId);
        assertThat(exchange.getPickupSlot()).isEqualTo(slot2);
        assertThat(exchange.isScheduleLocked()).isTrue();

        // Supplier & Buyer upload handover proof photographs
        byte[] pngHeader = { (byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a };
        var sProof = handoverProofService.uploadProofPhoto(
                supplier.getId(), lockedId, new MockMultipartFile("file", "sup.png", "image/png", pngHeader));
        var bProof = handoverProofService.uploadProofPhoto(
                buyer.getId(), lockedId, new MockMultipartFile("file", "buy.png", "image/png", pngHeader));
        assertThat(sProof.getSupplierProofUrl()).startsWith("/api/handover-proofs/files/handover-");
        assertThat(bProof.getBuyerProofUrl()).startsWith("/api/handover-proofs/files/handover-");

        String supFile = sProof.getSupplierProofUrl().substring(sProof.getSupplierProofUrl().lastIndexOf('/') + 1);
        assertThat(Files.isRegularFile(handoverProofService.getProofFilePath(supFile, buyer.getId(), false))).isTrue();
        assertThatThrownBy(() -> handoverProofService.getProofFilePath(supFile, outsider.getId(), false))
                .isInstanceOf(AccessDeniedException.class);
    }

    private User createUser(Role role) {
        User user = new User();
        user.setName("Database Test User");
        user.setEmail("test-" + UUID.randomUUID() + "@example.test");
        user.setPasswordHash("not-used-for-authentication");
        User savedUser = userRepository.saveAndFlush(user);

        UserRole userRole = new UserRole();
        userRole.setUser(savedUser);
        userRole.setRole(role);
        UserRole savedRole = userRoleRepository.saveAndFlush(userRole);
        if (savedUser.getUserRoles() == null) {
            savedUser.setUserRoles(new java.util.ArrayList<>());
        }
        savedUser.getUserRoles().add(savedRole);
        return savedUser;
    }

    private BusinessProfile createProfile(User supplier) {
        BusinessProfile profile = new BusinessProfile();
        profile.setUser(supplier);
        profile.setOrganizationName("Database Test Supplier");
        profile.setVerificationStatus(VerificationStatus.PENDING);
        return businessProfileRepository.saveAndFlush(profile);
    }

    private MaterialListing createListing(BusinessProfile profile) {
        MaterialListing listing = new MaterialListing();
        listing.setSupplier(profile);
        listing.setCategory("PLASTICS");
        listing.setQuantity(BigDecimal.ONE);
        listing.setAvailableQuantity(BigDecimal.ONE);
        listing.setUnit("KG");
        listing.setConditionGrade(ConditionGrade.GOOD);
        listing.setLocation("Test location");
        listing.setStatus(ListingStatus.ACTIVE);
        return materialListingRepository.saveAndFlush(listing);
    }
}
