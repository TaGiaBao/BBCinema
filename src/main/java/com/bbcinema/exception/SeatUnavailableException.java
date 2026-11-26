package com.bbcinema.exception;

import java.util.List;

public class SeatUnavailableException extends BusinessException {

    private final List<String> seatLabels;

    public SeatUnavailableException(List<String> seatLabels) {
        super("Ghế " + String.join(", ", seatLabels) + " vừa có người chọn. Vui lòng chọn ghế khác.");
        this.seatLabels = List.copyOf(seatLabels);
    }

    public List<String> getSeatLabels() {
        return seatLabels;
    }
}
