package com.bbcinema.service;

import com.bbcinema.entity.Booking;
import com.bbcinema.entity.enums.BookingStatus;
import com.bbcinema.exception.BusinessException;
import com.bbcinema.exception.NotFoundException;
import com.bbcinema.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class TicketPrintService {

    private final BookingRepository bookingRepository;
    private final Clock clock;

    public record PrintLog(int printCount, LocalDateTime lastPrintedAt) {
    }

    @Transactional
    public PrintLog recordPrint(String code) {
        String normalized = code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
        int updated = bookingRepository.incrementPrintCount(normalized, BookingStatus.PAID, LocalDateTime.now(clock));
        if (updated == 0) {
            Booking booking = bookingRepository.findDetailedByCode(normalized)
                    .orElseThrow(() -> new NotFoundException("Không tìm thấy đơn đặt vé " + normalized));
            throw new BusinessException("Đơn " + booking.getCode() + " " + booking.getStatus().getLabel().toLowerCase(Locale.ROOT)
                    + ", không thể in vé");
        }
        BookingRepository.PrintLog log = bookingRepository.findPrintLogByCode(normalized).orElseThrow();
        return new PrintLog(log.getPrintCount(), log.getLastPrintedAt());
    }
}
