
package com.reloop.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "exchanges")
@Getter
@Setter
@NoArgsConstructor
public class Exchange {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "request_id", nullable = false, unique = true)
    private ExchangeRequest exchangeRequest;

    @Column(name = "agreed_qty", nullable = false,
            precision = 12, scale = 2)
    private BigDecimal agreedQty;

    @Column(name = "pickup_slot")
    private LocalDateTime pickupSlot;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ExchangeStatus status = ExchangeStatus.SCHEDULED;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "buyer_schedule_confirmed", nullable = false)
    private boolean buyerScheduleConfirmed = false;

    @Column(name = "supplier_schedule_confirmed", nullable = false)
    private boolean supplierScheduleConfirmed = false;

    @Column(name = "schedule_locked", nullable = false)
    private boolean scheduleLocked = false;

    @Column(name = "reschedule_requested_by")
    private Long rescheduleRequestedBy;

    @Column(name = "reschedule_proposed_slot")
    private LocalDateTime rescheduleProposedSlot;
}
