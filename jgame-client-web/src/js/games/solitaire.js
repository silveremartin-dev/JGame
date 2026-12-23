/**
 * Solitaire Core for JGame Web (Klondike)
 * Supports server session mode with automatic client-side playable fallback.
 */
const SolitaireGame = {
    canvas: null,
    state: null,
    localMode: true,
    deck: [],
    selected: null,

    SUITS: ['SPADES', 'HEARTS', 'DIAMONDS', 'CLUBS'],
    SUIT_SYMBOLS: { SPADES: '♠', HEARTS: '♥', DIAMONDS: '♦', CLUBS: '♣' },
    RANKS: ['A', '2', '3', '4', '5', '6', '7', '8', '9', '10', 'J', 'Q', 'K'],

    init(container) {
        this.canvas = container;
        this.selected = null;
        this.startNewLocalGame();
    },

    startNewLocalGame() {
        this.localMode = true;
        this.selected = null;

        // Build & shuffle standard 52-card deck
        const cards = [];
        for (const suit of this.SUITS) {
            for (let i = 0; i < this.RANKS.length; i++) {
                cards.push({ suit, rank: this.RANKS[i], value: i + 1, faceUp: false });
            }
        }
        for (let i = cards.length - 1; i > 0; i--) {
            const j = Math.floor(Math.random() * (i + 1));
            [cards[i], cards[j]] = [cards[j], cards[i]];
        }

        // Deal 7 tableau piles
        const tableau = [[], [], [], [], [], [], []];
        for (let col = 0; col < 7; col++) {
            for (let row = 0; row <= col; row++) {
                const card = cards.pop();
                card.faceUp = (row === col);
                tableau[col].push(card);
            }
        }

        this.deck = cards;
        this.state = {
            gameId: 'solitaire',
            score: 0,
            moves: 0,
            boardState: {
                tableau,
                foundation: [[], [], [], []],
                waste: [],
                deckSize: this.deck.length
            }
        };
        this.render();
    },

    isRed(suit) {
        return suit === 'HEARTS' || suit === 'DIAMONDS';
    },

    escape(str) {
        return typeof escapeHtml === 'function'
            ? escapeHtml(str)
            : String(str ?? '').replace(/[&<>"']/g, m => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#039;' }[m]));
    },

    render() {
        if (!this.canvas || !this.state) return;

        const { boardState } = this.state;
        const wasteTop = boardState.waste.length > 0 ? boardState.waste[boardState.waste.length - 1] : null;
        const won = boardState.foundation.every(f => f.length === 13);

        this.canvas.innerHTML = `
            <div class="solitaire-toolbar">
                <span>Score: <strong>${Number(this.state.score) || 0}</strong></span>
                <span>Moves: <strong>${Number(this.state.moves) || 0}</strong></span>
                ${won ? '<span class="solitaire-win">🏆 Victory!</span>' : ''}
                <button class="btn btn-outline" onclick="SolitaireGame.startNewLocalGame()">New Game</button>
            </div>
            <div class="solitaire-board">
                <div class="top-row">
                    <div class="stock-waste">
                        <div class="card-pile stock" onclick="SolitaireGame.drawFromStock()">
                            ${boardState.deckSize > 0
                                ? `<div class="card back">🂠<br>${Number(boardState.deckSize)}</div>`
                                : '<div class="card-placeholder">↻</div>'}
                        </div>
                        <div class="card-pile waste ${this.selected?.type === 'waste' ? 'selected-pile' : ''}"
                             style="cursor: ${wasteTop ? 'grab' : 'default'};"
                             draggable="${Boolean(wasteTop)}"
                             ondragstart="SolitaireGame.dragStart(event, 'waste', 0)"
                             ondragend="SolitaireGame.dragEnd()"
                             onclick="SolitaireGame.handleClick('waste', 0)">
                            ${this.renderSingleCard(wasteTop)}
                        </div>
                    </div>
                    <div class="foundations">
                        ${boardState.foundation.map((f, i) => `
                            <div class="card-pile foundation"
                                 ondragover="SolitaireGame.allowDrop(event)"
                                 ondrop="SolitaireGame.drop(event, 'foundation', ${i})"
                                 onclick="SolitaireGame.handleClick('foundation', ${i})">
                                ${f.length > 0 ? this.renderSingleCard(f[f.length - 1]) : '<div class="card-placeholder">A</div>'}
                            </div>
                        `).join('')}
                    </div>
                </div>
                <div class="tableau">
                    ${boardState.tableau.map((col, i) => `
                        <div class="card-pile column ${this.selected?.type === 'tableau' && this.selected?.index === i ? 'selected-pile' : ''}"
                             style="min-height: ${Math.max(130, 130 + (col.length - 1) * 24)}px;"
                             ondragover="SolitaireGame.allowDrop(event)"
                             ondrop="SolitaireGame.drop(event, 'tableau', ${i})"
                             onclick="SolitaireGame.handleClick('tableau', ${i})">
                            ${this.renderTableauColumn(col, i)}
                        </div>
                    `).join('')}
                </div>
            </div>
        `;
    },

    renderSingleCard(card) {
        if (!card) return '<div class="card-placeholder"></div>';
        const symbol = this.SUIT_SYMBOLS[card.suit] || this.escape(card.suit);
        const colorClass = this.isRed(card.suit) ? 'card-red' : 'card-black';
        return `<div class="card face-up ${colorClass}"><span class="card-rank">${this.escape(card.rank)}</span><span class="card-suit">${symbol}</span></div>`;
    },

    renderTableauColumn(col, colIndex) {
        if (!col || col.length === 0) return '<div class="card-placeholder">K</div>';
        return col.map((card, idx) => {
            const topOffset = idx * 24;
            if (!card.faceUp) {
                return `<div class="card back fanned-card" style="top: ${topOffset}px;"></div>`;
            }
            const symbol = this.SUIT_SYMBOLS[card.suit] || this.escape(card.suit);
            const colorClass = this.isRed(card.suit) ? 'card-red' : 'card-black';
            return `<div class="card face-up fanned-card ${colorClass}"
                         style="top: ${topOffset}px; cursor: grab;"
                         draggable="true"
                         ondragstart="SolitaireGame.dragStart(event, 'tableau', ${colIndex}, ${idx})"
                         ondragend="SolitaireGame.dragEnd()">
                        <span class="card-rank">${this.escape(card.rank)}</span>
                        <span class="card-suit">${symbol}</span>
                    </div>`;
        }).join('');
    },

    drawFromStock() {
        const { boardState } = this.state;
        this.selected = null;
        if (this.deck.length > 0) {
            const card = this.deck.pop();
            card.faceUp = true;
            boardState.waste.push(card);
        } else if (boardState.waste.length > 0) {
            while (boardState.waste.length > 0) {
                const recycled = boardState.waste.pop();
                recycled.faceUp = false;
                this.deck.push(recycled);
            }
        }
        boardState.deckSize = this.deck.length;
        this.state.moves++;
        this.render();
    },

    canPlaceOnFoundation(card, foundation) {
        if (foundation.length === 0) return card.value === 1;
        const top = foundation[foundation.length - 1];
        return top.suit === card.suit && card.value === top.value + 1;
    },

    canPlaceOnTableau(card, column) {
        if (column.length === 0) return card.value === 13;
        const top = column[column.length - 1];
        if (!top.faceUp) return false;
        return this.isRed(card.suit) !== this.isRed(top.suit) && top.value === card.value + 1;
    },

    tryMove(sourceType, sourceIndex, targetType, targetIndex, cardIndex = null) {
        const { boardState } = this.state;
        let moved = false;

        if (sourceType === 'waste' && boardState.waste.length > 0) {
            const card = boardState.waste[boardState.waste.length - 1];
            if (targetType === 'foundation' && this.canPlaceOnFoundation(card, boardState.foundation[targetIndex])) {
                boardState.foundation[targetIndex].push(boardState.waste.pop());
                this.state.score += 10;
                moved = true;
            } else if (targetType === 'tableau' && this.canPlaceOnTableau(card, boardState.tableau[targetIndex])) {
                boardState.tableau[targetIndex].push(boardState.waste.pop());
                this.state.score += 5;
                moved = true;
            }
        } else if (sourceType === 'tableau') {
            const srcCol = boardState.tableau[sourceIndex];
            if (!srcCol || srcCol.length === 0) return false;
            const startIdx = cardIndex !== null ? cardIndex : srcCol.length - 1;
            const card = srcCol[startIdx];
            if (!card || !card.faceUp) return false;

            if (targetType === 'foundation' && startIdx === srcCol.length - 1) {
                if (this.canPlaceOnFoundation(card, boardState.foundation[targetIndex])) {
                    boardState.foundation[targetIndex].push(srcCol.pop());
                    this.state.score += 10;
                    moved = true;
                }
            } else if (targetType === 'tableau' && sourceIndex !== targetIndex) {
                if (this.canPlaceOnTableau(card, boardState.tableau[targetIndex])) {
                    const stack = srcCol.splice(startIdx);
                    boardState.tableau[targetIndex].push(...stack);
                    this.state.score += 5;
                    moved = true;
                }
            }

            if (moved && srcCol.length > 0 && !srcCol[srcCol.length - 1].faceUp) {
                srcCol[srcCol.length - 1].faceUp = true;
                this.state.score += 5;
            }
        }

        if (moved) {
            this.state.moves++;
            this.selected = null;
            this.render();
        }
        return moved;
    },

    handleClick(type, index) {
        const { boardState } = this.state;
        if (!this.selected) {
            if (type === 'waste' && boardState.waste.length > 0) {
                this.selected = { type: 'waste', index: 0 };
            } else if (type === 'tableau' && boardState.tableau[index].length > 0) {
                const col = boardState.tableau[index];
                const firstFaceUp = col.findIndex(c => c.faceUp);
                if (firstFaceUp >= 0) {
                    this.selected = { type: 'tableau', index, cardIndex: col.length - 1 };
                }
            }
            this.render();
        } else {
            if (this.selected.type === type && this.selected.index === index) {
                this.selected = null;
                this.render();
                return;
            }
            if (!this.tryMove(this.selected.type, this.selected.index, type, index, this.selected.cardIndex ?? null)) {
                this.selected = null;
                this.render();
            }
        }
    },

    dragStart(event, sourceType, sourceIndex, cardIndex = null) {
        event.stopPropagation();
        event.dataTransfer.setData('sourceType', sourceType);
        event.dataTransfer.setData('sourceIndex', String(sourceIndex));
        if (cardIndex !== null) {
            event.dataTransfer.setData('cardIndex', String(cardIndex));
        }
        event.target.classList.add('dragging');
    },

    dragEnd() {
        document.querySelectorAll('.dragging').forEach(el => el.classList.remove('dragging'));
    },

    allowDrop(event) {
        event.preventDefault();
    },

    drop(event, targetType, targetIndex) {
        event.preventDefault();
        const sourceType = event.dataTransfer.getData('sourceType');
        const sourceIndex = parseInt(event.dataTransfer.getData('sourceIndex'), 10);
        const cardIndexRaw = event.dataTransfer.getData('cardIndex');
        const cardIndex = cardIndexRaw !== '' ? parseInt(cardIndexRaw, 10) : null;

        this.tryMove(sourceType, sourceIndex, targetType, targetIndex, cardIndex);
        this.dragEnd();
    }
};

window.SolitaireGame = SolitaireGame;
