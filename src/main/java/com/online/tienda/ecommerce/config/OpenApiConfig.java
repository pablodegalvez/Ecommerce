package com.online.tienda.ecommerce.config;


import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    String descriptionMarkdown = """
            # API de Catálogo de Productos
            Bienvenido a la documentación oficial de este Ecommerce.

            ### 🚀 Características principales:
            * **Gestión CRUD** completa de productos.
            * **Paginación eficiente** optimizada en la base de datos.
            * **Seguridad robusta** mediante el uso de Tokens estandarizados *JWT*.

            > 🔒 **Nota de seguridad:** Para probar los endpoints de administración (POST/PUT/DELETE),
            > primero debes autenticarte en el módulo de `/api/auth/login` y pegar tu token en el botón **Authorize**.
            """;


    @Bean
    public OpenAPI customOpenAPI() {
        final String securitySchemeName = "bearerAuth";

        return new OpenAPI()
                .info(new io.swagger.v3.oas.models.info.Info()
                        .title("Api Rest de un Ecommerce")
                        .version("1.0")
                        .description(descriptionMarkdown)
                        .contact(new io.swagger.v3.oas.models.info.Contact()
                                .name("Pablo")))
                // Configurar el esquema de seguridad global para JWT
                .addSecurityItem(new SecurityRequirement().addList(securitySchemeName))
                .components(new Components()
                        .addSecuritySchemes(securitySchemeName,
                                new SecurityScheme()
                                        .name(securitySchemeName)
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")));
    }


}
