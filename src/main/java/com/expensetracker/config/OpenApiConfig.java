
package com.expensetracker.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;

import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;

import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME =
            "basicAuth";

    @Bean
    public OpenAPI finTrackOpenAPI() {

        return new OpenAPI()

                .info(

                        new Info()

                                .title("FinTrack REST API")

                                .version("1.0")

                                .description("""
                                        Smart Personal Finance
                                        Management System.

                                        Secure REST APIs for expense,
                                        income, budget and financial
                                        analytics management.

                                        Authentication:
                                        Use your registered email
                                        and password.

                                        All financial records are
                                        isolated by authenticated user.

                                        For POST, PUT and DELETE,
                                        first call GET /api/v1/csrf
                                        and send the returned token
                                        in the X-XSRF-TOKEN header
                                        with its matching cookie.
                                        """)

                                .contact(

                                        new Contact()
                                                .name("FinTrack Development")
                                )
                )

                .components(

                        new Components()

                                .addSecuritySchemes(

                                        SECURITY_SCHEME,

                                        new SecurityScheme()

                                                .name(SECURITY_SCHEME)

                                                .type(SecurityScheme.Type.HTTP)

                                                .scheme("basic")
                                )
                )

                .addSecurityItem(

                        new SecurityRequirement()
                                .addList(SECURITY_SCHEME)
                );
    }
}
