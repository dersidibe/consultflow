package com.consultflow.shared.configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * OpenAPI 3 configuration for ConsultFlow API documentation.
 * <p>
 * Configures API info, security schemes (JWT Bearer), and server URLs.
 */
@Configuration
public class OpenApiConfig {

    @Value("${consultflow.frontend.url:http://localhost:5173}")
    private String frontendUrl;

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("ConsultFlow API")
                .version("1.0.0")
                .description("""
                    Enterprise SaaS Platform for Client Transformation, Project Delivery & Revenue Management.
                    
                    ## Authentication
                    All endpoints (except authentication and health checks) require a valid JWT access token
                    in the Authorization header:
                    
                    ```
                    Authorization: Bearer <access_token>
                    ```
                    
                    Access tokens expire in 15 minutes. Use the refresh token endpoint to obtain a new access token.
                    
                    ## Multi-Tenancy
                    All data is scoped to the authenticated user's organization (tenant).
                    The tenant is automatically resolved from the user's organization membership.
                    
                    ## Error Responses
                    All errors follow RFC 9457 Problem Details format:
                    ```json
                    {
                      "type": "about:blank",
                      "title": "Error Title",
                      "status": 400,
                      "detail": "Human-readable error description",
                      "instance": "/api/v1/...",
                      "errorCode": "ERROR_CODE",
                      "correlationId": "uuid"
                    }
                    ```
                    
                    ## Rate Limiting
                    Authentication endpoints are rate limited. Excessive requests will return 429.
                    """)
                .contact(new Contact()
                    .name("ConsultFlow Team")
                    .email("support@consultflow.example")
                    .url("https://consultflow.example"))
                .license(new License()
                    .name("Apache 2.0")
                    .url("https://www.apache.org/licenses/LICENSE-2.0.html")))
            .servers(List.of(
                new Server().url("http://localhost:8080/api/v1").description("Local Development"),
                new Server().url("https://api.consultflow.example/v1").description("Production")
            ))
            .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
            .components(new Components()
                .addSecuritySchemes("bearerAuth", new SecurityScheme()
                    .type(SecurityScheme.Type.HTTP)
                    .scheme("bearer")
                    .bearerFormat("JWT")
                    .description("JWT access token obtained from /api/v1/auth/login")));
    }
}