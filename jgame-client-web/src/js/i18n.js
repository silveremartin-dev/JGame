/**
 * Simple i18n manager for JGame Web
 */
const SUPPORTED_LOCALES = ['en', 'fr', 'de', 'es', 'zh'];

const i18n = {
    currentLocale: 'en',
    translations: {},

    async init() {
        const stored = localStorage.getItem('jgame_language') || 'en';
        this.currentLocale = SUPPORTED_LOCALES.includes(stored) ? stored : 'en';
        await this.loadLocale(this.currentLocale);
        this.translatePage();
    },

    async loadLocale(locale) {
        const safeLocale = SUPPORTED_LOCALES.includes(locale) ? locale : 'en';
        try {
            const response = await fetch(`i18n/${safeLocale}.json`);
            if (!response.ok) {
                throw new Error(`HTTP ${response.status}`);
            }
            this.translations = await response.json();
            this.currentLocale = safeLocale;
            document.documentElement.lang = safeLocale;
        } catch (error) {
            console.error(`Failed to load locale ${safeLocale}:`, error);
            // Fallback to embedded basic EN if fetch fails (e.g. local file access)
            this.translations = {
                "app_name": "🎮 JGame Platform",
                "nav_games": "Games",
                "nav_scores": "Scores",
                "nav_settings": "Settings",
                "auth_login": "Login",
                "auth_register": "Register",
                "auth_logout": "Logout",
                "games_title": "🎲 Available Games",
                "play": "Play",
                "players": "players",
                "chess_name": "Chess",
                "chess_desc": "Classic 2-player strategy",
                "checkers_name": "Checkers",
                "checkers_desc": "Jump and capture",
                "goose_name": "Game of the Goose",
                "goose_desc": "Dice-based racing game",
                "solitaire_name": "Solitaire",
                "solitaire_desc": "Single-player cards"
            };
            this.currentLocale = 'en';
            document.documentElement.lang = 'en';
        }
    },

    t(key, params = []) {
        let text = this.translations[key] || key;
        params.forEach((p, i) => {
            text = text.replace(`{${i}}`, p);
        });
        return text;
    },

    translatePage() {
        document.querySelectorAll('[data-i18n]').forEach(el => {
            const key = el.getAttribute('data-i18n');
            el.textContent = this.t(key);
        });

        document.querySelectorAll('[data-i18n-placeholder]').forEach(el => {
            const key = el.getAttribute('data-i18n-placeholder');
            el.placeholder = this.t(key);
        });

        // Update games list if applicable
        if (typeof loadGames === 'function') {
            loadGames();
        }
    }
};

window.i18n = i18n;
