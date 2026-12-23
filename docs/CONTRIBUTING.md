# Contributing to JGame

Thank you for your interest in contributing to JGame! This guide outlines the workflow, coding standards, and quality requirements for contributors.

---

## Getting Started

### Prerequisites

- **Java**: JDK 25+
- **Maven**: 3.9+
- **Git**

### Setup

1. Fork the repository
2. Clone your fork:

   ```bash
   git clone https://github.com/YOUR-USERNAME/JGame.git
   ```

3. Build and test the project:

   ```bash
   mvn clean test
   ```

---

## Development Workflow

1. **Create a branch** following the naming conventions:
   - `feature/<name>` — New features
   - `fix/<name>` — Bug fixes
   - `docs/<name>` — Documentation updates
   - `refactor/<name>` — Code refactoring
2. **Make changes** following the code style and security guidelines below.
3. **Run tests**:

   ```bash
   mvn clean test
   ```

4. **Commit** using the standard prefixes:
   - `Add:` — New feature or class
   - `Fix:` — Bug fix
   - `Update:` — Enhancement to existing feature
   - `Remove:` — Remove feature/code
   - `Docs:` — Documentation only
   - `Refactor:` — Code refactoring
5. **Open a Pull Request** against `main`.

---

## Code Style

- **Indentation**: 4 spaces (no tabs)
- **Line length**: 100–120 characters maximum
- **Braces**: K&R style (opening brace on the same line)
- **Naming**:
  - Classes / Interfaces / Records / Enums: `PascalCase`
  - Methods / Variables / Fields: `camelCase`
  - Constants / Enum values: `UPPER_SNAKE_CASE`
  - Packages: `org.jgame.*`

---

## License Headers

All Java source files must include the standard MIT license header:

```java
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
```

---

## Security Guidelines

- Always hash passwords with `PasswordEncoderSingleton.encode(...)` (BCrypt cost 12, max 72 UTF-8 bytes).
- Never commit hardcoded JWT secrets, API keys, or production credentials.
- Sanitize user-generated text with `HtmlSanitizer` on the server and escape all dynamic DOM content on the web client.
- Use parameterized `PreparedStatement` queries in all DAOs.
- Ensure thread safety in shared server registries (`LobbyManager`, `ChatManager`, `TokenBlacklist`, `RateLimiter`).

---

## Internationalization (i18n)

Do not hardcode user-facing strings. Use `I18n.get("key.name")` and `I18n.format("key.name", arg)` (remembering to double apostrophes `''` in `MessageFormat` patterns).

Update all 5 resource bundles under `jgame-core/src/main/resources/i18n/`:

- `messages.properties` (English — default)
- `messages_fr.properties` (French)
- `messages_de.properties` (German)
- `messages_es.properties` (Spanish)
- `messages_zh.properties` (Chinese)

For the web client, update all 5 JSON files under `jgame-client-web/src/i18n/`.

---

## Adding a New Game Plugin

1. Create a Maven submodule under `jgame-games/jgame-game-<name>/` and add it to `jgame-games/pom.xml`.
2. Extend `AbstractGame` (or `AbstractBoardGame` / `AbstractCardGame` / `AbstractPuzzleGame`) for game rules.
3. Implement a JavaFX view (`<Name>FXPanel`) and optional AI extending `MinimaxAI` or `GameAI`.
4. Add `plugin.json` manifest and localized keys across all 5 i18n bundles.
5. Write unit and UI tests covering legal/illegal moves, win/draw states, and edge cases.

---

## Pull Request Checklist

- [ ] Code compiles cleanly on Java 25 (`mvn clean test`)
- [ ] All unit and UI tests pass with zero regressions
- [ ] New features and bug fixes include tests
- [ ] Javadoc is complete on public/protected APIs
- [ ] MIT license headers are present on all new `.java` files
- [ ] User-facing strings are externalized in all 5 i18n locales
