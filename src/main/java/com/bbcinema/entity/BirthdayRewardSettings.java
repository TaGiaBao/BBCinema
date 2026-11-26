package com.bbcinema.entity;

import com.bbcinema.entity.enums.DiscountType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "birthday_reward_settings")
@Getter
@Setter
@NoArgsConstructor
public class BirthdayRewardSettings {

    public static final long SINGLETON_ID = 1L;

    @Id
    private Long id = SINGLETON_ID;

    @Column(nullable = false)
    private boolean enabled = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type", nullable = false, length = 10)
    private DiscountType discountType = DiscountType.PERCENT;

    @Column(name = "discount_value", nullable = false, precision = 12, scale = 0)
    private BigDecimal discountValue = BigDecimal.valueOf(20);

    @Column(name = "max_discount", precision = 12, scale = 0)
    private BigDecimal maxDiscount = BigDecimal.valueOf(50_000);

    @Column(name = "min_order", precision = 12, scale = 0)
    private BigDecimal minOrder;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
