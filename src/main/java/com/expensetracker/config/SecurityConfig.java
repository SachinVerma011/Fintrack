package com.expensetracker.config;

import com.expensetracker.security.RequestRateLimiter;
import com.expensetracker.security.ProductionRateLimitFilter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;


import jakarta.servlet.http.HttpServletResponse;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationEntryPoint;
import org.springframework.security.web.context.NullSecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Value("${fintrack.security.hardening.enabled:false}")
    private boolean productionHardening;

    private final RequestRateLimiter productionLimiter =
            new RequestRateLimiter(10000);

    private void applyProductionHardening(
            HttpSecurity http) throws Exception {

        if (!productionHardening) {
            return;
        }

        http.headers(headers -> headers

                .frameOptions(frame -> frame.deny())

                .contentTypeOptions(Customizer.withDefaults())

                .referrerPolicy(referrer -> referrer.policy(
                        ReferrerPolicyHeaderWriter
                                .ReferrerPolicy.NO_REFERRER))

                .httpStrictTransportSecurity(hsts -> hsts
                        .includeSubDomains(false)
                        .maxAgeInSeconds(31536000))

                .contentSecurityPolicy(csp -> csp
                        .policyDirectives(
                                "default-src 'self'; "
                                + "object-src 'none'; "
                                + "base-uri 'self'; "
                                + "frame-ancestors 'none'; "
                                + "form-action 'self'")
                        .reportOnly())
        );

        http.addFilterAfter(
                new ProductionRateLimitFilter(
                        productionLimiter),
                CsrfFilter.class);
    }


    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // REST API Authentication Entry Point
    @Bean
    public BasicAuthenticationEntryPoint apiAuthenticationEntryPoint() {

        BasicAuthenticationEntryPoint entryPoint =
                new BasicAuthenticationEntryPoint() {

            @Override
            public void commence(
                    jakarta.servlet.http.HttpServletRequest request,
                    HttpServletResponse response,
                    org.springframework.security.core.AuthenticationException exception
            ) throws java.io.IOException {

                response.setStatus(
                        HttpServletResponse.SC_UNAUTHORIZED
                );

                response.setHeader(
                        "WWW-Authenticate",
                        "Basic realm=\"FinTrack API\""
                );

                response.setContentType("application/json");
                response.setCharacterEncoding("UTF-8");

                response.getWriter().write(
                        "{\"status\":401,"
                        + "\"error\":\"Unauthorized\","
                        + "\"message\":\"Authentication is required\"}"
                );
            }
        };

        entryPoint.setRealmName("FinTrack API");

        return entryPoint;
    }

    // REST API Security
    @Bean
    @Order(1)
    public SecurityFilterChain apiSecurityFilterChain(
            HttpSecurity http
    ) throws Exception {

        http
            .securityMatcher("/api/v1/**")

            .authorizeHttpRequests(auth -> auth
                .anyRequest().authenticated()
            )

            .sessionManagement(session -> session
                .sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS
                )
            )

            .securityContext(context -> context
                .securityContextRepository(
                    new NullSecurityContextRepository()
                )
            )

            .requestCache(cache -> cache.disable())

            .csrf(csrf -> csrf
                .csrfTokenRepository(
                    CookieCsrfTokenRepository.withHttpOnlyFalse()
                )
                .csrfTokenRequestHandler(
                    new CsrfTokenRequestAttributeHandler()
                )
            )

            .exceptionHandling(exception -> exception

                .authenticationEntryPoint(
                    apiAuthenticationEntryPoint()
                )

                .accessDeniedHandler((request, response, ex) -> {

                    response.setStatus(
                        HttpServletResponse.SC_FORBIDDEN
                    );

                    response.setContentType("application/json");
                    response.setCharacterEncoding("UTF-8");

                    response.getWriter().write(
                        "{\"status\":403,"
                        + "\"error\":\"Forbidden\","
                        + "\"message\":\"Access denied or invalid CSRF token\"}"
                    );
                })
            )

            .httpBasic(basic -> basic
                .authenticationEntryPoint(
                    apiAuthenticationEntryPoint()
                )
            )

            .formLogin(form -> form.disable())

            .logout(logout -> logout.disable());

        applyProductionHardening(http);
        return http.build();
    }

    // Web Application Security
    @Bean
    @Order(2)
    public SecurityFilterChain webSecurityFilterChain(
            HttpSecurity http,
            com.expensetracker.repository.UserRepository users
    ) throws Exception {

        if (productionHardening) {

            http.addFilterBefore(
                    new com.expensetracker.security.PasswordSessionFilter(users),
                    org.springframework.security.web.access.intercept.AuthorizationFilter.class);
        }

        http
            .authorizeHttpRequests(auth -> auth

                .requestMatchers(
                    org.springframework.http.HttpMethod.GET,
                    "/privacy",
                    "/terms"
                ).permitAll()

                .requestMatchers(
                    "/login",
                    "/register",
                    "/verify-email",
                    "/resend-verification",
                    "/forgot-password",
                    "/reset-password",
                    "/css/**",
                    "/js/**",
                    "/images/**",
                    "/favicon.ico"
                ).permitAll()

                .anyRequest().authenticated()
            )

            .formLogin(form -> form

                .loginPage("/login")

                .loginProcessingUrl("/login")

                .usernameParameter("email")

                .passwordParameter("password")

                .defaultSuccessUrl("/", true)

                .failureUrl("/login?error")

                .permitAll()
            )

            .logout(logout -> logout

                .logoutUrl("/logout")

                .logoutSuccessUrl("/login?logout")

                .invalidateHttpSession(true)

                .clearAuthentication(true)

                .deleteCookies("JSESSIONID")

                .permitAll()
            );

        applyProductionHardening(http);
        return http.build();
    }
}