package com.example.security;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(
            PasswordEncoder encoder,
            @Value("${app.security.viewer-password:}") String viewerPass,
            @Value("${app.security.staff-password:}") String staffPass) {
        if (viewerPass == null || viewerPass.isBlank() || staffPass == null || staffPass.isBlank()) {
            throw new IllegalStateException(
                    "Missing required APP_VIEWER_PASSWORD or APP_STAFF_PASSWORD environment configuration.");
        }

        UserDetails viewer = User.builder()
                .username("viewer")
                .password(encoder.encode(viewerPass))
                .roles("VIEWER")
                .build();

        UserDetails staff = User.builder()
                .username("staff")
                .password(encoder.encode(staffPass))
                .roles("STAFF", "VIEWER")
                .build();

        return new InMemoryUserDetailsManager(viewer, staff);
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        CsrfTokenRequestAttributeHandler requestHandler = new CsrfTokenRequestAttributeHandler();
        requestHandler.setCsrfRequestAttributeName(null);

        http
            .csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .csrfTokenRequestHandler(requestHandler)
            )
            .authorizeHttpRequests(auth -> auth
                // Public static UI assets, auth bootstrap endpoints, and minimal liveness check
                .requestMatchers("/", "/index.html", "/app.js", "/styles.css", "/favicon.ico").permitAll()
                .requestMatchers("/api/auth/csrf", "/api/auth/login", "/api/auth/me").permitAll()
                .requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()
                .requestMatchers("/actuator/**").hasRole("STAFF")

                // Authenticated read endpoints (both VIEWER and STAFF)
                .requestMatchers(HttpMethod.GET,
                        "/api/pets/**",
                        "/api/owners/**",
                        "/api/vaccines/**",
                        "/api/vaccinations/**",
                        "/api/reports/**").hasAnyRole("VIEWER", "STAFF")

                // Restricted state-changing endpoints (STAFF only)
                .requestMatchers(HttpMethod.POST, "/api/pets/**", "/api/owners/**", "/api/vaccinations/**").hasRole("STAFF")
                .requestMatchers(HttpMethod.PUT, "/api/pets/**", "/api/owners/**").hasRole("STAFF")
                .requestMatchers(HttpMethod.PATCH, "/api/pets/**").hasRole("STAFF")
                .requestMatchers(HttpMethod.DELETE, "/api/pets/**", "/api/owners/**").hasRole("STAFF")

                .anyRequest().authenticated()
            )
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((request, response, authException) -> {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    response.getWriter().write("{\"status\":401,\"error\":\"Unauthorized\",\"message\":\"Authentication required. Please sign in.\"}");
                })
                .accessDeniedHandler((request, response, accessDeniedException) -> {
                    response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    response.getWriter().write("{\"status\":403,\"error\":\"Forbidden\",\"message\":\"Access denied: insufficient privileges or missing/invalid CSRF token.\"}");
                })
            );

        return http.build();
    }
}
