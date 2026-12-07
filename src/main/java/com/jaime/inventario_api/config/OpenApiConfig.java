package com.jaime.inventario_api.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Swagger UI en /swagger-ui.html con botón "Authorize" para pegar el JWT. */
@Configuration
public class OpenApiConfig {

    private static final String ESQUEMA = "bearerAuth";

    @Bean
    OpenAPI inventarioOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Inventario API")
                        .version("1.0.0")
                        .description("API REST de gestión de inventario: productos, categorías, "
                                + "control de stock y autenticación JWT por roles (ADMIN / USER)."))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA))
                .components(new Components().addSecuritySchemes(ESQUEMA, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("Obtén el token en POST /api/auth/login y pégalo aquí (sin 'Bearer ').")));
    }
}
