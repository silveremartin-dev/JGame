/*
 * MIT License
 *
 * Copyright (c) 2022-2025 Silvere Martin-Michiellot, Google Gemini (Antigravity)
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package org.jgame.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import com.google.gson.reflect.TypeToken;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jgame.model.GameScore;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * HTTP client for communicating with JGame server REST API.
 *
 * @author Silvere Martin-Michiellot
 * @version 1.0
 */
public class GameApiClient {

    private static final Logger logger = LogManager.getLogger(GameApiClient.class);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);
    private static final Gson gson = new GsonBuilder()
            .registerTypeAdapter(Instant.class,
                    (JsonSerializer<Instant>) (src, t, ctx) -> new JsonPrimitive(src.toString()))
            .registerTypeAdapter(Instant.class,
                    (JsonDeserializer<Instant>) (json, t, ctx) -> Instant.parse(json.getAsString()))
            .registerTypeAdapter(Duration.class,
                    (JsonSerializer<Duration>) (src, t, ctx) -> new JsonPrimitive(src.toString()))
            .registerTypeAdapter(Duration.class,
                    (JsonDeserializer<Duration>) (json, t, ctx) -> Duration.parse(json.getAsString()))
            .create();

    private final HttpClient httpClient;
    private String baseUrl;
    private volatile String authToken;

    public GameApiClient(String serverUrl) {
        this.baseUrl = serverUrl.endsWith("/") ? serverUrl.substring(0, serverUrl.length() - 1) : serverUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    /**
     * Sets the authentication token for protected requests.
     */
    public void setAuthToken(String token) {
        this.authToken = token;
    }

    /**
     * Registers a new user.
     */
    public CompletableFuture<ApiResponse> register(String username, String password, String email) {
        Map<String, String> payload = new HashMap<>();
        payload.put("username", username != null ? username : "");
        payload.put("password", password != null ? password : "");
        payload.put("email", email != null ? email : "");
        String body = gson.toJson(payload);

        return post("/api/auth/register", body, false);
    }

    /**
     * Logs in a user.
     */
    public CompletableFuture<LoginResponse> login(String username, String password) {
        Map<String, String> payload = new HashMap<>();
        payload.put("username", username != null ? username : "");
        payload.put("password", password != null ? password : "");
        String body = gson.toJson(payload);

        return post("/api/auth/login", body, false)
                .thenApply(response -> {
                    if (response.success && response.body != null && !response.body.isBlank()) {
                        LoginResponse loginResponse = gson.fromJson(response.body, LoginResponse.class);
                        if (loginResponse != null && loginResponse.token != null) {
                            this.authToken = loginResponse.token;
                            return loginResponse;
                        }
                    }
                    return new LoginResponse(null, null, response.error != null ? response.error : "Invalid response");
                });
    }

    /**
     * Logs out the current user and clears the token.
     */
    public CompletableFuture<ApiResponse> logout() {
        return post("/api/auth/logout", "{}", true)
                .thenApply(response -> {
                    this.authToken = null;
                    return response;
                });
    }

    /**
     * Gets list of available games.
     */
    public CompletableFuture<List<GameInfo>> getGames() {
        return get("/api/games")
                .thenCompose(response -> {
                    if (response.success) {
                        List<GameInfo> games = gson.fromJson(response.body, new TypeToken<List<GameInfo>>() {
                        }.getType());
                        return CompletableFuture.completedFuture(games != null ? games : List.of());
                    }
                    return CompletableFuture.failedFuture(
                            new RuntimeException(response.error != null ? response.error : "Failed to fetch games"));
                });
    }

    /**
     * Gets user's scores.
     */
    public CompletableFuture<List<GameScore>> getUserScores() {
        return get("/api/user/scores")
                .thenApply(response -> {
                    if (response.success && response.body != null && !response.body.isBlank()) {
                        List<GameScore> scores = gson.fromJson(response.body, new TypeToken<List<GameScore>>() {
                        }.getType());
                        return scores != null ? scores : List.of();
                    }
                    return List.of();
                });
    }

    /**
     * Gets leaderboard for a game.
     */
    public CompletableFuture<List<GameScore>> getLeaderboard(String gameId, int limit) {
        if (gameId == null || !gameId.matches("^[a-zA-Z0-9_-]+$")) {
            return CompletableFuture.completedFuture(List.of());
        }
        int safeLimit = Math.max(1, Math.min(limit, 100));
        String encodedGameId = URLEncoder.encode(gameId, StandardCharsets.UTF_8);
        return get("/api/scores/" + encodedGameId + "/leaderboard?limit=" + safeLimit)
                .thenApply(response -> {
                    if (response.success && response.body != null && !response.body.isBlank()) {
                        List<GameScore> scores = gson.fromJson(response.body, new TypeToken<List<GameScore>>() {
                        }.getType());
                        return scores != null ? scores : List.of();
                    }
                    return List.of();
                });
    }

    private CompletableFuture<ApiResponse> get(String path) {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .timeout(REQUEST_TIMEOUT)
                .GET()
                .header("Content-Type", "application/json");

        String token = this.authToken;
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }

        return httpClient.sendAsync(builder.build(), HttpResponse.BodyHandlers.ofString())
                .thenApply(this::toApiResponse)
                .exceptionally(e -> {
                    logger.error("GET {} failed: {}", path, e.getMessage());
                    return new ApiResponse(false, null, e.getMessage());
                });
    }

    private CompletableFuture<ApiResponse> post(String path, String body, boolean requiresAuth) {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .timeout(REQUEST_TIMEOUT)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .header("Content-Type", "application/json");

        String token = this.authToken;
        if (requiresAuth && token != null) {
            builder.header("Authorization", "Bearer " + token);
        }

        return httpClient.sendAsync(builder.build(), HttpResponse.BodyHandlers.ofString())
                .thenApply(this::toApiResponse)
                .exceptionally(e -> {
                    logger.error("POST {} failed: {}", path, e.getMessage());
                    return new ApiResponse(false, null, e.getMessage());
                });
    }

    private ApiResponse toApiResponse(HttpResponse<String> response) {
        boolean success = response.statusCode() >= 200 && response.statusCode() < 300;
        return new ApiResponse(success, response.body(), success ? null : "HTTP " + response.statusCode());
    }

    // Response types
    public record ApiResponse(boolean success, String body, String error) {
    }

    public record LoginResponse(String token, String username, String error) {
        public boolean success() {
            return token != null;
        }
    }

    public record GameInfo(
            String id, String name, String version, String author,
            String description, int minPlayers, int maxPlayers) {
    }
}
