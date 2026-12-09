package com.example.booking_film;

import com.example.booking_film.repository.MovieSearchRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class BookingFilmApplicationTests {

    @MockitoBean
    private RedisMessageListenerContainer redisMessageListenerContainer;

    @MockitoBean
    private ElasticsearchOperations elasticsearchOperations;

    @MockitoBean
    private MovieSearchRepository movieSearchRepository;

    @LocalServerPort
    private int port;

    @Test
    void contextLoads() {
    }

    @Test
    void openApiYamlAndSwaggerUiShouldBeAccessible() throws Exception {
        HttpClient client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();

        HttpResponse<String> yamlResponse = client.send(
                HttpRequest.newBuilder().uri(URI.create("http://localhost:" + port + "/openapi.yaml")).GET().build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertThat(yamlResponse.statusCode()).isEqualTo(200);
        assertThat(yamlResponse.body())
                .contains("openapi: 3.0.3")
                .contains("CineBook API")
                .contains("bearerAuth")
                .contains("/api/auth/login")
                .contains("/api/bookings")
                .contains("/api/payments/vnpay/callback");

        HttpResponse<String> swaggerConfig = client.send(
                HttpRequest.newBuilder().uri(URI.create("http://localhost:" + port + "/v3/api-docs/swagger-config")).GET().build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertThat(swaggerConfig.statusCode()).isEqualTo(200);
        assertThat(swaggerConfig.body()).contains("\"/openapi.yaml\"");

        HttpResponse<String> swaggerUi = client.send(
                HttpRequest.newBuilder().uri(URI.create("http://localhost:" + port + "/swagger-ui/index.html")).GET().build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertThat(swaggerUi.statusCode()).isEqualTo(200);
        assertThat(swaggerUi.body()).contains("Swagger UI");
    }

}
