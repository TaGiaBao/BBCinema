package com.bbcinema.scheduler;

import com.bbcinema.config.BankQrProperties;
import com.bbcinema.service.BankTransferService;
import com.bbcinema.service.SepayClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class BankTransferPoller {

    private final BankQrProperties properties;
    private final BankTransferService bankTransferService;
    private final SepayClient sepayClient;

    @Scheduled(fixedDelayString = "${app.bank-qr.poll-interval-ms:5000}", initialDelay = 10_000)
    public void poll() {
        if (!properties.isAutomatic()) {
            return;
        }
        LocalDateTime oldest = bankTransferService.oldestWaiting();
        if (oldest == null) {
            return;
        }
        try {
            for (SepayClient.Transaction t : sepayClient.incomingSince(oldest.minusMinutes(2))) {
                if (bankTransferService.handleIncoming(t.content(), t.amountIn(), "SePay " + t.referenceNumber())) {
                    log.info("Bank transfer {} paid a booking", t.referenceNumber());
                }
            }
        } catch (Exception e) {
            log.warn("Could not read transfers from SePay: {}", e.getMessage());
        }
    }
}
