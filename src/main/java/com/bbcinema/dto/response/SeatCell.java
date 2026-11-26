package com.bbcinema.dto.response;

import com.bbcinema.entity.enums.SeatStatus;
import com.bbcinema.entity.enums.SeatType;

import java.math.BigDecimal;

public record SeatCell(
        Long showtimeSeatId,
        String label,
        int number,
        SeatType type,
        SeatStatus status,
        BigDecimal price,
        int x,
        int width) {

    public boolean isGap() {
        return showtimeSeatId == null;
    }

    public boolean isAvailable() {
        return status == SeatStatus.AVAILABLE;
    }
}
