package com.bbcinema.entity;

import com.bbcinema.entity.enums.SeatStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "showtime_seats",
        uniqueConstraints = @UniqueConstraint(columnNames = {"showtime_id", "seat_id"}),
        indexes = @Index(name = "idx_ss_status_expiry", columnList = "status, hold_expires_at"))
@Getter
@Setter
@NoArgsConstructor
public class ShowtimeSeat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "showtime_id")
    private Showtime showtime;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seat_id")
    private Seat seat;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SeatStatus status = SeatStatus.AVAILABLE;

    @Column(nullable = false, precision = 12, scale = 0)
    private BigDecimal price;

    @Column(name = "hold_expires_at")
    private LocalDateTime holdExpiresAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id")
    private Booking booking;

    @Enumerated(EnumType.STRING)
    @Column(name = "audience_type", length = 10)
    private com.bbcinema.entity.enums.AudienceType audienceType;

    @Column(name = "audience_discount", precision = 12, scale = 0)
    private BigDecimal audienceDiscount;

    @Version
    private Long version;

    public com.bbcinema.entity.enums.AudienceType getTicketType() {
        return audienceType == null ? com.bbcinema.entity.enums.AudienceType.ADULT : audienceType;
    }

    public BigDecimal getChargedPrice() {
        return audienceDiscount == null ? price : price.subtract(audienceDiscount);
    }

    public void hold(Booking booking, LocalDateTime expiresAt) {
        this.status = SeatStatus.HELD;
        this.booking = booking;
        this.holdExpiresAt = expiresAt;
        this.audienceType = null;
        this.audienceDiscount = null;
    }

    public void markBooked() {
        this.status = SeatStatus.BOOKED;
        this.holdExpiresAt = null;
    }

    public void release() {
        this.status = SeatStatus.AVAILABLE;
        this.booking = null;
        this.holdExpiresAt = null;
        this.audienceType = null;
        this.audienceDiscount = null;
    }
}
