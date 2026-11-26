package com.bbcinema.service;

import com.bbcinema.entity.Booking;
import com.bbcinema.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MockPaymentService {

    private final BookingService bookingService;
    private final BankTransferService bankTransferService;
    private final VnPayService vnPayService;

    public boolean isAllowed() {
        return !bankTransferService.isAvailable() && !vnPayService.isEnabled();
    }

    public Booking pay(String code, Long userId) {
        if (!isAllowed()) {
            throw new BusinessException("Vui lòng chọn một hình thức thanh toán");
        }
        return bookingService.payWithMock(code, userId);
    }
}
