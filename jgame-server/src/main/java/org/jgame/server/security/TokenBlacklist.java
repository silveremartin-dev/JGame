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
package org.jgame.server.security;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * JWT token blacklist for token revocation.
 * 
 * <p>
 * Stores revoked tokens until they would have expired anyway.
 * In production, use Redis or a distributed cache.
 * </p>
 *
 * @author Google Gemini (Antigravity)
 * @version 1.0
 */
public class TokenBlacklist {

    private static final Logger logger = LogManager.getLogger(TokenBlacklist.class);
    private static TokenBlacklist instance;

    private final Map<String, Instant> blacklist = new ConcurrentHashMap<>();
    private final Map<String, Instant> userRevocations = new ConcurrentHashMap<>();

    private TokenBlacklist() {
        // Start cleanup thread
        Thread cleanupThread = new Thread(this::cleanupExpired, "TokenBlacklistCleanup");
        cleanupThread.setDaemon(true);
        cleanupThread.start();
    }

    public static synchronized TokenBlacklist getInstance() {
        if (instance == null) {
            instance = new TokenBlacklist();
        }
        return instance;
    }

    /**
     * Revokes a token.
     *
     * @param token      the JWT token to revoke
     * @param expiryTime when the token would naturally expire
     */
    public void revoke(String token, Instant expiryTime) {
        if (token == null || token.isBlank()) {
            return;
        }
        Instant effectiveExpiry = expiryTime != null ? expiryTime : Instant.now().plusSeconds(86_400);
        blacklist.put(token, effectiveExpiry);
        logger.info("Token revoked, will be cleaned up at {}", effectiveExpiry);
    }

    /**
     * Checks if a token has been revoked.
     *
     * @param token the JWT token to check
     * @return true if revoked, false if valid
     */
    public boolean isRevoked(String token) {
        if (token == null) {
            return false;
        }
        Instant expiry = blacklist.get(token);
        if (expiry == null) {
            return false;
        }
        if (expiry.isBefore(Instant.now())) {
            blacklist.remove(token, expiry);
            return false;
        }
        return true;
    }

    /**
     * Revokes all tokens issued before now for a user (e.g., on password change).
     *
     * @param userId the user ID
     */
    public void revokeAllForUser(String userId) {
        if (userId == null || userId.isBlank()) {
            return;
        }
        userRevocations.put(userId, Instant.now());
        logger.info("Revoking all prior tokens for user: {}", userId);
    }

    /**
     * Checks whether a token issued at {@code issuedAt} has been invalidated by a
     * user-wide revocation.
     *
     * @param userId   the user ID
     * @param issuedAt token issue timestamp
     * @return true if the token was issued before the user's revocation timestamp
     */
    public boolean isRevokedForUser(String userId, Instant issuedAt) {
        if (userId == null || issuedAt == null) {
            return false;
        }
        Instant revokedAt = userRevocations.get(userId);
        return revokedAt != null && !issuedAt.isAfter(revokedAt);
    }

    /**
     * Cleans up expired tokens from the blacklist.
     */
    private void cleanupExpired() {
        while (!Thread.currentThread().isInterrupted()) {
            try {
                Thread.sleep(60_000); // Check every minute

                Instant now = Instant.now();
                int before = blacklist.size();
                blacklist.entrySet().removeIf(entry -> entry.getValue().isBefore(now));
                int removed = before - blacklist.size();

                if (removed > 0) {
                    logger.debug("Cleaned up {} expired tokens from blacklist", removed);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    /**
     * Gets the size of the blacklist.
     */
    public int size() {
        return blacklist.size();
    }

    /**
     * Clears the blacklist (for testing).
     */
    public void clear() {
        blacklist.clear();
        userRevocations.clear();
    }
}
