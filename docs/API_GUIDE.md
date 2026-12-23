# JGame REST API Guide

**Version**: 2.2  
**Last Updated**: December 2026

---

## Overview

JGame provides a RESTful API built with **Javalin 6** for user authentication, game catalog discovery, ratings, user profiles, and leaderboards. Protected endpoints use **JWT (HMAC-SHA256)** with server-side token revocation via `TokenBlacklist`.

## Base URL

```text
http://localhost:8080
```

All API endpoints are mounted under `/api` (except `/health`).

---

## Authentication & Session Management

### Register User

Rate-limited to 5 attempts per minute per IP.
- **Username**: 3–32 characters (`[a-zA-Z0-9_]`)
- **Password**: 8 characters minimum, 72 UTF-8 bytes maximum (BCrypt limit), must contain at least one letter and one digit
- **Email**: Optional; validated if provided

```http
POST /api/auth/register
Content-Type: application/json

{
  "username": "player1",
  "password": "Password123!",
  "email": "player1@example.com"
}
```

**Response** (`201 Created`):

```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "username": "player1"
}
```

### Login

Rate-limited to 5 attempts per minute per IP.

```http
POST /api/auth/login
Content-Type: application/json

{
  "username": "player1",
  "password": "Password123!"
}
```

**Response** (`200 OK`):

```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "username": "player1"
}
```

### Logout

Revokes the supplied Bearer JWT in the server-side `TokenBlacklist` (O(1) lookup, automatic expiration cleanup).

```http
POST /api/auth/logout
Authorization: Bearer <token>
```

**Response** (`200 OK`):

```json
{
  "message": "Logged out successfully"
}
```

### Using JWT Tokens

Include the token in the `Authorization` header for all protected routes (`/api/user/*`, `/api/ratings/*`, `/api/scores/*`):

```http
Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...
```

---

## User Profile & Stats (JWT Required)

### Get Profile

```http
GET /api/user/profile
Authorization: Bearer <token>
```

**Response** (`200 OK`):

```json
{
  "userId": "1",
  "username": "player1",
  "role": "user"
}
```

### Update Profile

Updates `email` and/or `password`. Blank values are rejected with `400 Bad Request`. Changing the password automatically revokes all previously issued tokens for the user.

```http
PUT /api/user/profile
Authorization: Bearer <token>
Content-Type: application/json

{
  "email": "newemail@example.com",
  "password": "NewPassword123!"
}
```

**Response** (`200 OK`):

```json
{
  "message": "Profile updated successfully"
}
```

### Get User Scores

```http
GET /api/user/scores
Authorization: Bearer <token>
```

**Response** (`200 OK`):

```json
[
  {
    "userId": "player1",
    "gameId": "chess",
    "points": 1250,
    "gamesPlayed": 23,
    "wins": 15,
    "losses": 8,
    "totalTime": "PT1H30M",
    "lastPlayed": "2026-12-23T10:00:00Z"
  }
]
```

---

## Game Discovery (Public)

### List All Games

Supports optional search (`q`) and sorting (`sort=name`).

```http
GET /api/games?sort=name&q=chess
```

**Response** (`200 OK`):

```json
[
  {
    "id": "chess",
    "name": "Chess",
    "version": "1.0",
    "author": "JGame",
    "description": "Classic chess game",
    "rules": "Standard chess rules",
    "minPlayers": 2,
    "maxPlayers": 2,
    "metadata": {}
  }
]
```

### Get Game Details

```http
GET /api/games/{gameId}
```

Returns `200 OK` with the `GameDescriptor`, or `404 Not Found` (`{"error": "Game not found"}`).

---

## Ratings & Reviews

### Get Game Ratings (Public)

```http
GET /api/games/{gameId}/ratings
```

**Response** (`200 OK`):

```json
{
  "ratings": [
    {
      "userId": "player1",
      "gameId": "chess",
      "stars": 5,
      "comment": "Superb implementation!",
      "createdAt": "2026-12-23T09:30:00Z",
      "updatedAt": "2026-12-23T09:30:00Z"
    }
  ],
  "average": 4.8,
  "count": 12
}
```

### Submit Rating (JWT Required)

Comments are sanitized via `HtmlSanitizer` and truncated to 500 characters. `stars` must be between `1` and `5`.

```http
POST /api/ratings/{gameId}
Authorization: Bearer <token>
Content-Type: application/json

{
  "stars": 5,
  "comment": "Great strategic depth!"
}
```

**Response** (`201 Created`): Returns the created `GameRating`.

### Update Rating (JWT Required)

```http
PUT /api/ratings/{gameId}
Authorization: Bearer <token>
Content-Type: application/json

{
  "stars": 4,
  "comment": "Updated review"
}
```

**Response**: `200 OK` with the updated `GameRating`, or `404 Not Found` if no rating exists for the user.

### Delete Rating (JWT Required)

```http
DELETE /api/ratings/{gameId}
Authorization: Bearer <token>
```

**Response**: `204 No Content` on success, or `404 Not Found`.

---

## Leaderboards (JWT Required)

### Get Game Leaderboard

`limit` defaults to `10` and is clamped to `[1, 100]`.

```http
GET /api/scores/{gameId}/leaderboard?limit=10
Authorization: Bearer <token>
```

**Response** (`200 OK`):

```json
[
  {
    "userId": "grandmaster",
    "gameId": "chess",
    "points": 2500,
    "gamesPlayed": 45,
    "wins": 40,
    "losses": 5
  }
]
```

---

## Health Check (Public)

```http
GET /health
```

**Response** (`200 OK`, `text/plain`):

```text
OK
```

---

## Error Handling & Status Codes

| Status Code | Description |
|---|---|
| `200 OK` | Request succeeded |
| `201 Created` | Resource created |
| `204 No Content` | Deletion succeeded with empty body |
| `400 Bad Request` | Validation failure or malformed JSON payload |
| `401 Unauthorized` | Missing, invalid, or revoked JWT token |
| `404 Not Found` | Requested game, rating, or route not found |
| `409 Conflict` | Username already registered |
| `429 Too Many Requests` | Rate limit exceeded |
| `500 Internal Server Error` | Unhandled server error |

**Standard Error Format**:

```json
{
  "error": "Error description message"
}
```

---

## Client Code Integration

### Java Client Example

```java
GameApiClient client = new GameApiClient("http://localhost:8080");
client.login("player1", "Password123!").thenAccept(res -> {
    if (res.success()) {
        System.out.println("Logged in as: " + res.username());
    }
});
```

### JavaScript Web Client Example

```javascript
const api = new JGameAPI("http://localhost:8080");
await api.login("player1", "Password123!");
const games = await api.getGames();
```
