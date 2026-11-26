package com.bbcinema.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.bbcinema.dto.response.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.session.NullAuthenticatedSessionStrategy;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.security.web.header.writers.StaticHeadersWriter;
import org.springframework.security.web.util.matcher.RequestMatcher;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    static final String CONTENT_SECURITY_POLICY = String.join("; ",
            "default-src 'self'",
            "script-src 'self' 'unsafe-inline'",
            "style-src 'self' 'unsafe-inline' https://fonts.googleapis.com",
            "font-src 'self' https://fonts.gstatic.com data:",
            "img-src 'self' data: blob: https:",
            "media-src 'self' blob:",
            "frame-src 'self' https://www.youtube.com https://www.youtube-nocookie.com",
            "connect-src 'self'",
            "object-src 'none'",
            "base-uri 'self'",
            "frame-ancestors 'self'");

    static final String PERMISSIONS_POLICY = "camera=(self), geolocation=(self), microphone=(), payment=(), usb=()";

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final CustomUserDetailsService userDetailsService;
    private final ObjectMapper objectMapper;
    private final ObjectProvider<ClientRegistrationRepository> googleClients;
    private final ObjectProvider<GoogleLoginSuccessHandler> googleLoginSuccessHandler;
    private final ObjectProvider<com.bbcinema.repository.CounterShiftRepository> shiftRepository;
    private final TokenCookies tokenCookies;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return provider::authenticate;
    }

    private boolean inOpenShift() {
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof AppUserPrincipal user) || user.getRole() != com.bbcinema.entity.enums.Role.STAFF) {
            return false;
        }
        return shiftRepository.getObject().findFirstByStaffIdAndClosedAtIsNullOrderByOpenedAtDesc(user.getId()).isPresent();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                        .sessionAuthenticationStrategy(new NullAuthenticatedSessionStrategy())
                        .requireCsrfProtectionMatcher(csrfRequired()))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/css/**", "/js/**", "/images/**", "/uploads/**", "/webjars/**",
                                "/favicon.ico", "/error", "/error/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/movies/*/reviews").authenticated()
                        .requestMatchers("/", "/movies/**", "/schedule", "/cinemas", "/prices", "/news/**",
                                "/select-cinema", "/login", "/register", "/internal/login",
                                "/forgot-password", "/reset-password", "/oauth2/**", "/login/oauth2/**",
                                "/register/check-email", "/verify-email", "/verify-email/resend").permitAll()
                        .requestMatchers("/demo/mailbox", "/demo/mailbox/**").permitAll()
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/payment/vnpay-return", "/payment/vnpay-ipn").permitAll()
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/movies/**", "/api/cinemas/**", "/api/showtimes/**",
                                "/api/ticket-prices", "/api/combos").permitAll()
                        .requestMatchers("/api/admin/**", "/admin/cinemas/**", "/admin/prices/**", "/admin/combos/**",
                                "/admin/promotions/**", "/admin/posts/**", "/admin/banners/**", "/admin/users/**",
                                "/admin/inventory/items/**", "/admin/inventory/requests/*/review", "/admin/audit", "/admin/audit/**").hasRole("ADMIN")
                        .requestMatchers("/admin/**").hasAnyRole("ADMIN", "MANAGER")
                        .requestMatchers("/staff/**").hasAnyRole("STAFF", "MANAGER")
                        .anyRequest().authenticated())
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, e) -> onUnauthenticated(request, response))
                        .accessDeniedHandler((request, response, e) -> onForbidden(request, response)))
                .logout(logout -> logout
                        .logoutRequestMatcher(request -> "POST".equals(request.getMethod())
                                && (request.getContextPath() + "/logout").equals(request.getRequestURI()) && !inOpenShift())
                        .addLogoutHandler((request, response, auth) -> tokenCookies.clear(response))
                        .logoutSuccessHandler((request, response, auth) -> response.sendRedirect(
                                request.getContextPath() + ("internal".equals(request.getParameter("area"))
                                        ? "/internal/login?logout" : "/?logout"))))
                .addFilterBefore(jwtAuthenticationFilter, org.springframework.security.web.authentication.logout.LogoutFilter.class)
                .headers(h -> h
                        .frameOptions(f -> f.sameOrigin())
                        .contentSecurityPolicy(csp -> csp.policyDirectives(CONTENT_SECURITY_POLICY))
                        .referrerPolicy(r -> r.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                        .addHeaderWriter(new StaticHeadersWriter("Permissions-Policy", PERMISSIONS_POLICY)));
        if (googleClients.getIfAvailable() != null) {
            http.oauth2Login(o -> o
                    .loginPage("/login")
                    .successHandler(googleLoginSuccessHandler.getObject())
                    .failureHandler((request, response, e) -> response.sendRedirect(
                            request.getContextPath() + "/login?google=failed")));
        }
        return http.build();
    }

    private static RequestMatcher csrfRequired() {
        return request -> {
            String method = request.getMethod();
            if ("GET".equals(method) || "HEAD".equals(method) || "OPTIONS".equals(method) || "TRACE".equals(method)) {
                return false;
            }
            String auth = request.getHeader("Authorization");
            if (auth != null && auth.startsWith("Bearer ")) {
                return false;
            }
            String path = request.getRequestURI().substring(request.getContextPath().length());
            return !path.startsWith("/api/auth/") && !path.equals("/payment/vnpay-ipn");
        };
    }

    private static boolean isApi(HttpServletRequest request) {
        return request.getRequestURI().substring(request.getContextPath().length()).startsWith("/api/");
    }

    private void onUnauthenticated(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (isApi(request)) {
            writeJson(response, HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized", "Vui lòng đăng nhập");
            return;
        }
        String target = request.getRequestURI().substring(request.getContextPath().length());
        if (request.getQueryString() != null) {
            target += "?" + request.getQueryString();
        }
        String loginPage = isInternalArea(target) ? "/internal/login" : "/login";
        response.sendRedirect(request.getContextPath() + loginPage + "?redirect="
                + URLEncoder.encode(target, StandardCharsets.UTF_8));
    }

    static boolean isInternalArea(String path) {
        return path.equals("/admin") || path.startsWith("/admin/") || path.startsWith("/admin?")
                || path.equals("/staff") || path.startsWith("/staff/") || path.startsWith("/staff?");
    }

    private void onForbidden(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (isApi(request)) {
            writeJson(response, HttpServletResponse.SC_FORBIDDEN, "Forbidden", "Bạn không có quyền thực hiện thao tác này");
            return;
        }
        response.sendError(HttpServletResponse.SC_FORBIDDEN);
    }

    private void writeJson(HttpServletResponse response, int status, String error, String message) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getWriter(), ApiError.of(status, error, message));
    }

}
