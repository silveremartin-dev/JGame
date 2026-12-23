/**
 * JGame API Client
 * Authors: Google Gemini (Antigravity), Silvere Martin-Michiellot
 */

class JGameAPI {
    constructor(baseUrl = 'http://localhost:8080') {
        this.baseUrl = baseUrl;
        this.token = localStorage.getItem('jgame_token');
    }

    setToken(token) {
        this.token = token;
        if (token) {
            localStorage.setItem('jgame_token', token);
        } else {
            localStorage.removeItem('jgame_token');
        }
    }

    async request(endpoint, options = {}) {
        const headers = {
            'Content-Type': 'application/json',
            ...options.headers
        };

        if (this.token) {
            headers['Authorization'] = `Bearer ${this.token}`;
        }

        try {
            const response = await fetch(`${this.baseUrl}${endpoint}`, {
                ...options,
                headers
            });

            if (response.status === 204) {
                return null;
            }

            const contentType = response.headers.get('content-type') || '';
            const data = contentType.includes('application/json')
                ? await response.json()
                : await response.text();

            if (!response.ok) {
                const message = (data && typeof data === 'object' && data.error) ? data.error : `Request failed (HTTP ${response.status})`;
                throw new Error(message);
            }

            return data;
        } catch (error) {
            console.error('API Error:', error);
            throw error;
        }
    }

    // Auth
    async register(username, password, email = '') {
        return this.request('/api/auth/register', {
            method: 'POST',
            body: JSON.stringify({ username, password, email })
        });
    }

    async login(username, password) {
        const data = await this.request('/api/auth/login', {
            method: 'POST',
            body: JSON.stringify({ username, password })
        });
        if (data.token) {
            this.setToken(data.token);
        }
        return data;
    }

    async logout() {
        if (this.token) {
            try {
                await this.request('/api/auth/logout', { method: 'POST' });
            } catch (e) {
                console.warn('Logout API call failed:', e);
            }
        }
        this.setToken(null);
    }

    // Games
    async getGames(search = '', sort = 'name') {
        const params = new URLSearchParams();
        if (search) params.set('q', search);
        if (sort) params.set('sort', sort);
        return this.request(`/api/games?${params}`);
    }

    async getGame(gameId) {
        return this.request(`/api/games/${encodeURIComponent(gameId)}`);
    }

    async getGameRatings(gameId) {
        return this.request(`/api/games/${encodeURIComponent(gameId)}/ratings`);
    }

    // User
    async getProfile() {
        return this.request('/api/user/profile');
    }

    async getScores() {
        return this.request('/api/user/scores');
    }

    // Ratings
    async createRating(gameId, stars, comment = '') {
        return this.request(`/api/ratings/${encodeURIComponent(gameId)}`, {
            method: 'POST',
            body: JSON.stringify({ stars, comment })
        });
    }

    // Leaderboard
    async getLeaderboard(gameId, limit = 10) {
        const safeLimit = Math.max(1, Math.min(Number(limit) || 10, 100));
        return this.request(`/api/scores/${encodeURIComponent(gameId)}/leaderboard?limit=${safeLimit}`);
    }

    // Sessions (Gameplay)
    async createSession(gameId) {
        return this.request('/api/sessions', {
            method: 'POST',
            body: JSON.stringify({ gameId })
        });
    }

    async getSession(sessionId) {
        return this.request(`/api/sessions/${encodeURIComponent(sessionId)}`);
    }

    async executeAction(sessionId, actionType, parameters = {}) {
        return this.request(`/api/sessions/${encodeURIComponent(sessionId)}/actions`, {
            method: 'POST',
            body: JSON.stringify({ actionType, parameters })
        });
    }
}

// Global instance
const api = new JGameAPI();
