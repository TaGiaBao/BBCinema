package com.bbcinema.config;

import com.bbcinema.service.MemberCodeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Order(2)
@RequiredArgsConstructor
public class MemberCodeBackfill implements ApplicationRunner {

    private final MemberCodeService memberCodeService;

    @Override
    public void run(ApplicationArguments args) {
        try {
            memberCodeService.backfillMissing();
        } catch (RuntimeException e) {
            log.warn("Member code backfill failed, will retry on the next start: {}", e.getMessage());
        }
    }
}
