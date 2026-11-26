package com.bbcinema.entity;

import com.bbcinema.entity.enums.PaymentMethod;
import com.bbcinema.entity.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payments")
@Getter
@Setter
@NoArgsConstructor
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id")
    private Booking booking;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private PaymentMethod method;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private PaymentStatus status = PaymentStatus.PENDING;

    @Column(nullable = false, precision = 12, scale = 0)
    private BigDecimal amount;

    @Column(name = "transaction_ref", length = 60)
    private String transactionRef;

    @Column(name = "gateway_transaction_no", length = 60)
    private String gatewayTransactionNo;

    @Column(name = "amount_received", precision = 12, scale = 0)
    private BigDecimal amountReceived;

    @Column(name = "change_amount", precision = 12, scale = 0)
    private BigDecimal changeAmount;

    @Column(name = "refunded_at")
    private LocalDateTime refundedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "refunded_by_id")
    private User refundedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "refund_shift_id")
    private CounterShift refundShift;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;
}
