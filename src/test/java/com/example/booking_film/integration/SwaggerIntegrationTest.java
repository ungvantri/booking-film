package com.example.booking_film.integration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

class SwaggerIntegrationTest extends BaseIntegrationTest {

    @Test
    @DisplayName("GET /openapi.yaml trả về 200 OK cùng đặc tả OpenAPI 3.0.3 đầy đủ")
    void testOpenApiYamlAccessible() {
        ResponseEntity<String> response = restTemplate.getForEntity("/openapi.yaml", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody())
                .isNotNull()
                .contains("openapi: 3.0.3")
                .contains("CineBook API")
                .contains("bearerAuth")
                .contains("/api/auth/login")
                .contains("/api/bookings");
    }

    @Test
    @DisplayName("GET /swagger-ui/index.html và swagger-config trỏ về /openapi.yaml")
    void testSwaggerUiPointsToStaticYaml() {
        ResponseEntity<String> config = restTemplate.getForEntity("/v3/api-docs/swagger-config", String.class);
        assertThat(config.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(config.getBody()).contains("\"/openapi.yaml\"");

        ResponseEntity<String> ui = restTemplate.getForEntity("/swagger-ui/index.html", String.class);
        assertThat(ui.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(ui.getBody()).contains("Swagger UI");
    }
}
