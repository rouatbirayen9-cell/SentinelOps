package com.sentinelops;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.micrometer.metrics.test.autoconfigure.AutoConfigureMetrics;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

@AutoConfigureMetrics
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    useMainMethod = SpringBootTest.UseMainMethod.ALWAYS
)
class SentinelOpsApplicationTests {

    @LocalServerPort
    private int port;

    private final HttpClient client = HttpClient.newHttpClient();

    private HttpResponse<String> request(String path) throws Exception {
        return client.send(
            HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + path))
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build(),
            HttpResponse.BodyHandlers.ofString()
        );
    }

    @Test
    void contextLoads() {
        assertTrue(port > 0);
    }

    @Test
    void dashboardIsAccessible() throws Exception {
        var response = request("/");
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("SentinelOps"));
    }

    @Test
    void applicationHealthIsUp() throws Exception {
        var response = request("/actuator/health");
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"UP\""));
    }

    @Test
    void prometheusMetricsAreAvailable() throws Exception {
        var response = request("/actuator/prometheus");
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("jvm_memory_used_bytes"));
    }

    @Test
    void sensitiveEndpointIsNotExposed() throws Exception {
        var response = request("/actuator/env");
        assertEquals(404, response.statusCode());
    }

    @Test
    void unknownEndpointReturnsNotFound() throws Exception {
        var response = request("/nonexistent");
        assertEquals(404, response.statusCode());
    }
}