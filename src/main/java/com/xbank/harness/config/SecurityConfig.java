package com.xbank.harness.config;

import com.xbank.harness.security.CdeVerifier;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Stateless Spring Security configuration enforcing FAPI2 DPoP + mTLS thumbprint verification
 * on Open Finance and PCI-DSS CDE endpoints while permitting container health probes.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    public static final String FAPI2_VERIFIED_ATTR = "xbank.fapi2.verified"; // gitleaks:allow

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, CdeVerifier cdeVerifier) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/health/**", "/actuator/health/**", "/actuator/info").permitAll()
                        .requestMatchers("/api/v1/accounts/**", "/api/v1/cards/**", "/api/v1/cde/**").authenticated()
                        .anyRequest().permitAll())
                .addFilterBefore(new Fapi2CdeSecurityFilter(cdeVerifier), UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    static class Fapi2CdeSecurityFilter extends OncePerRequestFilter {

        private final CdeVerifier cdeVerifier;

        Fapi2CdeSecurityFilter(CdeVerifier cdeVerifier) {
            this.cdeVerifier = cdeVerifier;
        }

        @Override
        protected void doFilterInternal(
                HttpServletRequest request,
                HttpServletResponse response,
                FilterChain filterChain) throws ServletException, IOException {
            String requestPath = request.getRequestURI();
            if (!cdeVerifier.isProtectedOpenFinanceRoute(requestPath)) {
                filterChain.doFilter(request, response);
                return;
            }

            String fullUrl = request.getRequestURL() != null ? request.getRequestURL().toString() : requestPath;
            CdeVerifier.VerificationResult result = cdeVerifier.verify(
                    request.getMethod(),
                    fullUrl,
                    request.getHeader(CdeVerifier.HEADER_AUTHORIZATION),
                    request.getHeader(CdeVerifier.HEADER_DPOP),
                    request.getHeader(CdeVerifier.HEADER_CLIENT_CERT_SHA256));

            if (!result.allowed()) {
                SecurityContextHolder.clearContext();
                response.setStatus(result.httpStatus());
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                response.getWriter().write("{\"error\":\"" + result.errorCode()
                        + "\",\"message\":\"" + result.reason().replace("\"", "'") + "\"}");
                return;
            }

            String role = cdeVerifier.isCdeRoute(requestPath) ? "ROLE_CDE_FAPI2_CLIENT" : "ROLE_OPEN_FINANCE_CLIENT";
            UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                    request.getHeader(CdeVerifier.HEADER_CLIENT_CERT_SHA256),
                    null,
                    List.of(new SimpleGrantedAuthority(role)));
            SecurityContextHolder.getContext().setAuthentication(auth);
            request.setAttribute(FAPI2_VERIFIED_ATTR, Boolean.TRUE);
            filterChain.doFilter(request, response);
        }
    }
}
