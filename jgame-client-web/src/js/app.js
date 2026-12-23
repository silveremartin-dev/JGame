/**
 * JGame Web Application
 * Authors: Google Gemini (Antigravity), Silvere Martin-Michiellot
 */

// State
let currentUser = null;
let solitaireScriptPromise = null;
const games = [
    { id: 'chess', name: 'Chess', icon: '♟️', description: 'Classic 2-player strategy', minPlayers: 2, maxPlayers: 2, rating: 4.5 },
    { id: 'checkers', name: 'Checkers', icon: '🔴', description: 'Jump and capture', minPlayers: 2, maxPlayers: 2, rating: 4.2 },
    { id: 'goose', name: 'Game of the Goose', icon: '🦆', description: 'Dice-based racing game', minPlayers: 2, maxPlayers: 6, rating: 4.0 },
    { id: 'solitaire', name: 'Solitaire', icon: '🃏', description: 'Single-player cards', minPlayers: 1, maxPlayers: 1, rating: 4.3 }
];

// Initialize
document.addEventListener('DOMContentLoaded', async () => {
    await i18n.init();
    loadGames();
    setupNavigation();
    checkAuth();
});

// Navigation
function setupNavigation() {
    document.querySelectorAll('.nav-link').forEach(link => {
        link.addEventListener('click', (e) => {
            e.preventDefault();
            const sectionId = link.getAttribute('href').substring(1);
            showSection(sectionId);

            document.querySelectorAll('.nav-link').forEach(l => l.classList.remove('active'));
            link.classList.add('active');
        });
    });
}

function showSection(id) {
    document.querySelectorAll('.section').forEach(s => s.classList.remove('active'));
    document.getElementById(id)?.classList.add('active');
}

// Games
function loadGames() {
    renderGamesList();
}

function renderGamesList() {
    const grid = document.getElementById('gameGrid');
    if (!grid) return;

    const query = (document.getElementById('searchInput')?.value || '').trim().toLowerCase();
    const sortBy = document.getElementById('sortSelect')?.value || 'name';

    let list = games.filter(g => {
        if (!query) return true;
        const localizedName = i18n.t(g.id + '_name').toLowerCase();
        const localizedDesc = i18n.t(g.id + '_desc').toLowerCase();
        return localizedName.includes(query)
            || localizedDesc.includes(query)
            || g.name.toLowerCase().includes(query)
            || g.description.toLowerCase().includes(query);
    });

    if (sortBy === 'name') {
        list.sort((a, b) => i18n.t(a.id + '_name').localeCompare(i18n.t(b.id + '_name')));
    } else if (sortBy === 'rating') {
        list.sort((a, b) => b.rating - a.rating);
    } else if (sortBy === 'players') {
        list.sort((a, b) => b.maxPlayers - a.maxPlayers);
    }

    grid.innerHTML = list.map(game => createGameCard(game)).join('');
}

function createGameCard(game) {
    const playersSuffix = escapeHtml(i18n.t('players'));
    const playersRange = game.minPlayers === game.maxPlayers
        ? `${game.minPlayers} ${playersSuffix}`
        : `${game.minPlayers}-${game.maxPlayers} ${playersSuffix}`;
    const safeId = escapeHtml(game.id);

    return `
        <div class="game-card">
            <div class="game-icon">${escapeHtml(game.icon)}</div>
            <div class="game-name">${escapeHtml(i18n.t(game.id + '_name'))}</div>
            <div class="game-desc">${escapeHtml(i18n.t(game.id + '_desc'))}</div>
            <div class="game-meta">
                <span>👥 ${playersRange}</span>
                <span class="game-rating">⭐ ${escapeHtml(String(game.rating))}</span>
            </div>
            <button class="btn btn-success" onclick="playGame('${safeId}')">${escapeHtml(i18n.t('play'))}</button>
        </div>
    `;
}

function playGame(gameId) {
    const game = games.find(g => g.id === gameId);
    if (!game) return;

    showSection('play');
    document.getElementById('currentGameName').innerText = i18n.t(game.id + '_name');

    if (gameId === 'solitaire') {
        initSolitaire();
    } else {
        document.getElementById('gameCanvas').innerHTML = `<p>${escapeHtml(i18n.t('game_not_implemented'))}</p>`;
    }
}

async function initSolitaire() {
    const canvas = document.getElementById('gameCanvas');
    canvas.innerHTML = '<div class="solitaire-board">Loading Solitaire...</div>';

    try {
        if (!window.SolitaireGame) {
            if (!solitaireScriptPromise) {
                solitaireScriptPromise = new Promise((resolve, reject) => {
                    const script = document.createElement('script');
                    script.src = 'js/games/solitaire.js';
                    script.onload = resolve;
                    script.onerror = () => {
                        solitaireScriptPromise = null;
                        reject(new Error('Failed to load solitaire.js'));
                    };
                    document.body.appendChild(script);
                });
            }
            await solitaireScriptPromise;
        }
        window.SolitaireGame.init(canvas);
    } catch (error) {
        console.error(error);
        canvas.innerHTML = '<p class="muted">Failed to load Solitaire.</p>';
    }
}

// Search & Sort
document.getElementById('searchInput')?.addEventListener('input', renderGamesList);
document.getElementById('sortSelect')?.addEventListener('change', renderGamesList);

// Auth
function checkAuth() {
    const token = localStorage.getItem('jgame_token');
    const username = localStorage.getItem('jgame_username');
    if (token && username) {
        currentUser = username;
        updateAuthUI();
    }
}

// Security helper to prevent XSS
function escapeHtml(str) {
    if (!str) return '';
    return String(str)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#039;');
}

function updateAuthUI() {
    const authArea = document.getElementById('authArea');
    if (!authArea) return;
    if (currentUser) {
        authArea.innerHTML = `
            <span style="color: white;">👤 ${escapeHtml(currentUser)}</span>
            <button class="btn btn-outline" onclick="logout()">${i18n.t('auth_logout')}</button>
        `;
    } else {
        authArea.innerHTML = `
            <button class="btn btn-primary" onclick="showLogin()">${i18n.t('auth_login')}</button>
            <button class="btn btn-outline" onclick="showRegister()">${i18n.t('auth_register')}</button>
        `;
    }
}

function showLogin() {
    document.getElementById('loginModal').classList.add('show');
}

function showRegister() {
    document.getElementById('registerModal').classList.add('show');
}

function closeModal(id) {
    document.getElementById(id)?.classList.remove('show');
    if (id === 'loginModal') {
        const pwd = document.getElementById('loginPassword');
        if (pwd) pwd.value = '';
    } else if (id === 'registerModal') {
        const pwd = document.getElementById('regPassword');
        if (pwd) pwd.value = '';
    }
}

async function login() {
    const username = document.getElementById('loginUsername').value;
    const password = document.getElementById('loginPassword').value;

    try {
        const data = await api.login(username, password);
        currentUser = data.username;
        localStorage.setItem('jgame_username', currentUser);
        updateAuthUI();
        closeModal('loginModal');
    } catch (error) {
        alert(i18n.t('error_login') + ': ' + error.message);
    }
}

async function register() {
    const username = document.getElementById('regUsername').value;
    const email = document.getElementById('regEmail').value;
    const password = document.getElementById('regPassword').value;

    try {
        await api.register(username, password, email);
        alert('Registration successful! Please login.');
        closeModal('registerModal');
        showLogin();
    } catch (error) {
        alert(i18n.t('error_register') + ': ' + error.message);
    }
}

async function logout() {
    await api.logout();
    currentUser = null;
    localStorage.removeItem('jgame_username');
    updateAuthUI();
}

// Settings
async function saveSettings() {
    const rawUrl = (document.getElementById('serverUrl').value || '').trim();
    const language = document.getElementById('language').value;

    let normalizedUrl;
    try {
        const parsed = new URL(rawUrl);
        if (parsed.protocol !== 'http:' && parsed.protocol !== 'https:') {
            throw new Error('Only http:// and https:// URLs are supported');
        }
        normalizedUrl = parsed.origin + parsed.pathname.replace(/\/+$/, '');
    } catch (e) {
        alert('Invalid server URL: ' + e.message);
        return;
    }

    const previousUrl = api.baseUrl;
    localStorage.setItem('jgame_server', normalizedUrl);
    localStorage.setItem('jgame_language', language);
    api.baseUrl = normalizedUrl;

    // Clear active token if server URL changed to prevent token exfiltration
    if (previousUrl !== normalizedUrl && api.token) {
        api.setToken(null);
        currentUser = null;
        localStorage.removeItem('jgame_username');
    }

    // Switch language
    await i18n.loadLocale(language);
    i18n.translatePage();
    updateAuthUI();

    alert(i18n.t('success_settings'));
}

// Load saved settings
window.addEventListener('load', () => {
    const savedServer = localStorage.getItem('jgame_server');
    const savedLang = localStorage.getItem('jgame_language');

    if (savedServer) {
        document.getElementById('serverUrl').value = savedServer;
        api.baseUrl = savedServer;
    }
    if (savedLang) {
        document.getElementById('language').value = savedLang;
    }
});
