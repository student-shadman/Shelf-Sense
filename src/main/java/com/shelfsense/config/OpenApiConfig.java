package com.shelfsense.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;

import org.springframework.context.annotation.Configuration;

@Configuration
@SecurityScheme(
        name = "csrf",
        type = SecuritySchemeType.APIKEY,
        in = SecuritySchemeIn.HEADER,
        paramName = "X-CSRF-TOKEN",
        description = "Paste the token from GET /api/v1/csrf for the current session.")
@OpenAPIDefinition(
        info =
                @Info(
                        title = "ShelfSense",
                        version = "v1",
                        description = "Authenticated single-store retail operations"))
public class OpenApiConfig {}
