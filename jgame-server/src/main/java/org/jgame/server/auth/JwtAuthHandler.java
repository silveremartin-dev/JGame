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
package org.jgame.server.auth;

import io.javalin.http.Context;
import io.javalin.http.Handler;
import io.javalin.http.UnauthorizedResponse;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jgame.server.security.TokenBlacklist;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Properties;

/**
 * JWT authentication handler for protected routes.
 * 
 * <p>
 * Loads secret key from environment variable JGAME_JWT_SECRET,
 * falling back to application.properties if not set.
 * </p>
 *
 * @author Silvere Martin-Michiellot
 * @version 2.1
 */
public class JwtAuthHandler implements Handler {

    private static final Logger logger = LogManager.getLogger(JwtAuthHandler.class);
    private static final int MIN_SECRET_BYTES = 32;
    private static final long DEFAULT_EXPIRATION_MS = 24 * 60 * 60 * 1000; // 24 hours

    private final SecretKey key;
    private final long expirationMs;

    public JwtAuthHandler() {
        this.key = loadSecretKey();
        this.expirationMs = loadExpirationMs();
        logger.info("JWT handler initialized (secret from {})",
                System.getenv("JGAME_JWT_SECRET") != null ? "environment" : "config/ephemeral");
    }

    private SecretKey loadSecretKey() {
        // Priority 1: Environment variable
        String envSecret = System.getenv("JGAME_JWT_SECRET");
        if (envSecret != null && !envSecret.isBlank()) {
            return buildKeyFromSecret(envSecret, "JGAME_JWT_SECRET");
        }

        // Priority 2: application.properties
        Properties props = loadProperties();
        String propSecret = props.getProperty("jwt.secret");
        if (propSecret != null && !propSecret.isBlank() && !propSecret.startsWith("${")) {
            return buildKeyFromSecret(propSecret, "application.properties (jwt.secret)");
        }

        // Priority 3: Ephemeral random 256-bit key for local dev/testing (never hardcoded)
        logger.warn("JGAME_JWT_SECRET is not configured; generating ephemeral random 256-bit key. "
                + "Set JGAME_JWT_SECRET in production so tokens survive restarts.");
        return Jwts.SIG.HS256.key().build();
    }

    private SecretKey buildKeyFromSecret(String secret, String source) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "JWT secret from " + source + " must be at least " + MIN_SECRET_BYTES + " bytes (256 bits)");
        }
        return Keys.hmacShaKeyFor(bytes);
    }

    private long loadExpirationMs() {
        Properties props = loadProperties();
        String hours = props.getProperty("jwt.expiration.hours", "24");
        try {
            return Long.parseLong(hours) * 60 * 60 * 1000;
        } catch (NumberFormatException e) {
            return DEFAULT_EXPIRATION_MS;
        }
    }

    private Properties loadProperties() {
        Properties props = new Properties();
        try (InputStream is = getClass().getResourceAsStream("/application.properties")) {
            if (is != null) {
                props.load(is);
            }
        } catch (IOException e) {
            logger.warn("Could not load application.properties");
        }
        return props;
    }

    @Override
    public void handle(Context ctx) throws Exception {
        String authHeader = ctx.header("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            logger.warn("Missing or invalid Authorization header");
            throw new UnauthorizedResponse("Missing authentication token");
        }

        String token = authHeader.substring(7);

        // Check blacklist
        if (TokenBlacklist.getInstance().isRevoked(token)) {
            logger.warn("Revoked token used");
            throw new UnauthorizedResponse("Token has been revoked");
        }

        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            String subject = claims.getSubject();
            Date issuedAt = claims.getIssuedAt();
            if (subject != null && issuedAt != null
                    && TokenBlacklist.getInstance().isRevokedForUser(subject, issuedAt.toInstant())) {
                logger.warn("Token invalidated by user-wide revocation for subject {}", subject);
                throw new UnauthorizedResponse("Token has been revoked");
            }

            // Store user info in context for later use
            ctx.attribute("userId", subject);
            ctx.attribute("username", claims.get("username", String.class));

        } catch (UnauthorizedResponse e) {
            throw e;
        } catch (Exception e) {
            logger.warn("Invalid JWT token: {}", e.getMessage());
            throw new UnauthorizedResponse("Invalid authentication token");
        }
    }

    /**
     * Generates a JWT token for a user.
     *
     * @param userId   user ID
     * @param username username
     * @return JWT token
     */
    public String generateToken(String userId, String username) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expirationMs);

        return Jwts.builder()
                .subject(userId)
                .claim("username", username)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(key)
                .compact();
    }

    /**
     * Revokes a token.
     * 
     * @param token the token string (without Bearer prefix)
     */
    public void revokeToken(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            Instant expiry = claims.getExpiration().toInstant();
            TokenBlacklist.getInstance().revoke(token, expiry);
        } catch (Exception e) {
            logger.warn("Failed to revoke token: {}", e.getMessage());
        }
    }
}
