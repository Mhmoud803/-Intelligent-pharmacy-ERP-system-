package com.erp.inventory.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI erpOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("ERP Backend API")
                        .description("Unified ERP backend: auth, inventory, purchases, warehouse, supplier.")
                        .version("1.0.0")
                        .contact(new Contact().name("ERP Team")))
                .servers(List.of(
                        new Server().url("/").description("Current host")
                ));
    }

    /**
     * Inventory-only API group. GET /v3/api-docs/inventory returns OpenAPI JSON for all inventory endpoints.
     */
    @Bean
    public GroupedOpenApi inventoryApi() {
        return GroupedOpenApi.builder()
                .group("inventory")
                .pathsToMatch(
                        "/api/products/**",
                        "/api/batches/**",
                        "/api/categories/**",
                        "/api/ingredients/**",
                        "/api/locations/**",
                        "/api/measurement-units/**",
                        "/api/stock-levels/**",
                        "/api/shelves/**",
                        "/api/inventory/**"
                )
                .build();
    }
}
