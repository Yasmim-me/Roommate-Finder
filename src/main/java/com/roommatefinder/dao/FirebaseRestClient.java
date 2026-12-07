package com.roommatefinder.dao;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Component
public class FirebaseRestClient {
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private final ObjectMapper mapper;

    public FirebaseRestClient(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public JsonNode get(String url, String bearerToken) {
        return send(HttpRequest.newBuilder(URI.create(url)).GET(), bearerToken);
    }

    public JsonNode post(String url, JsonNode body, String bearerToken) {
        return send(HttpRequest.newBuilder(URI.create(url))
                .POST(HttpRequest.BodyPublishers.ofString(body.toString())), bearerToken);
    }

    public JsonNode patch(String url, JsonNode body, String bearerToken) {
        return send(HttpRequest.newBuilder(URI.create(url))
                .method("PATCH", HttpRequest.BodyPublishers.ofString(body.toString())), bearerToken);
    }

    public void delete(String url, String bearerToken) {
        send(HttpRequest.newBuilder(URI.create(url)).DELETE(), bearerToken);
    }

    private JsonNode send(HttpRequest.Builder builder, String bearerToken) {
        builder.timeout(Duration.ofSeconds(20)).header("Content-Type", "application/json");
        if (bearerToken != null && !bearerToken.isBlank()) {
            builder.header("Authorization", "Bearer " + bearerToken);
        }
        try {
            HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            JsonNode body = response.body() == null || response.body().isBlank()
                    ? mapper.createObjectNode() : mapper.readTree(response.body());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                String message = body.path("error").path("message").asText("Firebase request failed");
                throw new RemoteServiceException(response.statusCode(), message);
            }
            return body;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new RemoteServiceException(503, "Firebase request was interrupted");
        } catch (IOException ex) {
            throw new RemoteServiceException(503, "Firebase is temporarily unavailable");
        }
    }
}
