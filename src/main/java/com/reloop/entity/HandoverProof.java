
package com.reloop.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "handover_proofs")
@Getter
@Setter
@NoArgsConstructor
public class HandoverProof {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exchange_id", nullable = false, unique = true)
    private Exchange exchange;

    @Column(name = "supplier_qty", precision = 12, scale = 2)
    private BigDecimal supplierQty;

    @Column(name = "buyer_qty", precision = 12, scale = 2)
    private BigDecimal buyerQty;

    @Column(name = "proof_url", length = 500)
    private String proofUrl;

    @Column(name = "buyer_proof_url", length = 500)
    private String buyerProofUrl;

    @Column(name = "supplier_proof_url", length = 500)
    private String supplierProofUrl;

    @Column(name = "supplier_confirmed")
    private Boolean supplierConfirmed = false;

    @Column(name = "buyer_confirmed")
    private Boolean buyerConfirmed = false;

    @Column(name = "confirmed_at")
    private LocalDateTime confirmedAt;

    @Column(name = "discrepancy_notes", columnDefinition = "TEXT")
    private String discrepancyNotes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;
}
