package com.bbcinema.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

@ConfigurationProperties(prefix = "app.security")
public record AppSecurityProperties(
        @DefaultValue("false") boolean cookieSecure,
        @DefaultValue("false") boolean trustForwardedFor,
        @DefaultValue Login login) {

    public record Login(
            @DefaultValue("5") int maxFailuresPerAccount,
            @DefaultValue("20") int maxFailuresPerIp,
            @DefaultValue("15m") Duration window,
            @DefaultValue("15m") Duration lockDuration,
            @DefaultValue("10000") int maxTrackedKeys) {
    }
}
