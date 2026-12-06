package org.example.conversation;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ExampleHttpEndpointTest {
    @Test
    void servesJsonAtTheExampleEndpoint() throws Exception {
        HttpServer server = ExampleHttpEndpoint.create(new InetSocketAddress("127.0.0.1", 0));
        server.start();
        try {
            String base = "http://127.0.0.1:" + server.getAddress().getPort();
            HttpClient client = HttpClient.newHttpClient();

            HttpResponse<String> get = request(client, base + "/api/example", "GET");
            assertEquals(200, get.statusCode());
            assertEquals("application/json; charset=utf-8", get.headers().firstValue("Content-Type").orElseThrow());
            assertEquals("Hello from the HTTP endpoint",
                    new ObjectMapper().readTree(get.body()).path("message").asText());

            assertEquals(404, request(client, base + "/api/example/missing", "GET").statusCode());
            HttpResponse<String> post = request(client, base + "/api/example", "POST");
            assertEquals(405, post.statusCode());
            assertEquals("GET", post.headers().firstValue("Allow").orElseThrow());
        } finally {
            server.stop(0);
        }
    }

    private static HttpResponse<String> request(HttpClient client, String url, String method) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create(url))
                        .timeout(Duration.ofSeconds(5))
                        .method(method, HttpRequest.BodyPublishers.noBody())
                        .build(),
                HttpResponse.BodyHandlers.ofString());
    }
}
