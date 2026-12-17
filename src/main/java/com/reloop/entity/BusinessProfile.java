package com.reloop.entity;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
@Entity
@Table(name= "business_profiles")
@Getter
@Setter
@NoArgsConstructor
public class BusinessProfile {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;
    @Column(name = "organization_name", nullable = false, length = 150)
    private String organizationName;
    @Column(name = "business_type", length = 100)
    private String businessType;
    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status")
    private VerificationStatus verificationStatus = VerificationStatus.PENDING;
    @Column(name = "service_area")
    private String serviceArea;
    @Column(name = "verification_notes")
    private String verificationNotes;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "verified_by")
    private User verifiedBy;
    @Column(name = "verified_at")
    private LocalDateTime verifiedAt;
}