package com.lge.winx.config.swagger;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;
// import io.swagger.v3.oas.annotations.security.SecurityRequirement;
// import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
// import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "LG WINX Backend API",
                version = "1.0.0",
                description = "REST API documentation for the LG WINX backend service.",
                contact = @Contact(name = "LG WINX Backend Team"),
                license = @License(name = "Proprietary")
        ),
        servers = {
                @Server(url = "/api/be", description = "Default server (context path)")
        }
        // security = {
        //         @SecurityRequirement(name = "bearerAuth")
        // }
)
// @SecurityScheme(
//         name = "bearerAuth",
//         type = SecuritySchemeType.HTTP,
//         scheme = "bearer",
//         bearerFormat = "JWT"
// )
public class SwaggerConfig {
    // OpenAPI configuration for Swagger UI and cookie-based authentication.
}
