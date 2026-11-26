package com.bbcinema.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Slf4j
@Component
public class BrowserOpener {

    private static final String OPENED = "bbcinema.browserOpened";

    private final boolean enabled;
    private final String baseUrl;

    public BrowserOpener(@Value("${app.open-browser:false}") boolean enabled, @Value("${server.port:8080}") int port) {
        this.enabled = enabled;
        this.baseUrl = "http://localhost:" + port;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void open() {
        if (!enabled || System.getProperty(OPENED) != null
                || !System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("windows")) {
            return;
        }
        System.setProperty(OPENED, "true");
        try {
            new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", baseUrl).start();
            log.info("Opened {} in the browser", baseUrl);
        } catch (Exception e) {
            log.info("Open {} in your browser", baseUrl);
        }
    }
}
