package com.expensetracker.config;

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

        return http.build();
    }

    // Web Application Security
    @Bean
    @Order(2)
    public SecurityFilterChain webSecurityFilterChain(
            HttpSecurity http
    ) throws Exception {

        http
            .authorizeHttpRequests(auth -> auth

                .requestMatchers(
                    "/login",
                    "/register",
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

        return http.build();
    }
}