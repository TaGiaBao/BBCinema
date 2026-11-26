package com.bbcinema.security;

import com.bbcinema.config.AppProperties;
import com.bbcinema.config.AppSecurityProperties;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@RequiredArgsConstructor
public class TokenCookies {

    private final JwtService jwtService;
    private final AppProperties properties;
    private final AppSecurityProperties securityProperties;

    public void signIn(HttpServletResponse response, AppUserPrincipal user) {
        write(response, jwtService.generateToken(user), Duration.ofSeconds(jwtService.getLifetimeSeconds()));
    }

    public void clear(HttpServletResponse response) {
        write(response, "", Duration.ZERO);
    }

    private void write(HttpServletResponse response, String value, Duration maxAge) {
        ResponseCookie cookie = ResponseCookie.from(properties.jwt().cookieName(), value)
                .httpOnly(true)
                .secure(securityProperties.cookieSecure())
                .sameSite("Lax")
                .path("/")
                .maxAge(maxAge)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
