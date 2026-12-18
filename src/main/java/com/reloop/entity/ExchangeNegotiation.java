
package com.reloop.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "exchange_negotiations")
@Getter
@Setter
@NoArgsConstructor
public class ExchangeNegotiation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "request_id", nullable = false)
    private ExchangeRequest exchangeRequest;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "proposed_by", nullable = false)
    private User proposedBy;

    @Column(name = "proposed_quantity", nullable = false,
            precision = 12, scale = 2)
    private BigDecimal proposedQuantity;

    @Column(name = "proposed_terms", columnDefinition = "TEXT")
    private String proposedTerms;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;
}
