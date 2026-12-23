# URL Shortener

A full-stack URL shortener built with Spring Boot 3, PostgreSQL, React, Vite, and Tailwind CSS. It supports generated short codes, custom aliases, click tracking, per-link statistics, a management list, and deletion of unwanted links.

## Project Overview

The application exposes a JSON REST API under `/api/v1` and a redirect route at `/{shortCode}`. The React frontend is built into the Spring Boot static resources, so one process serves both the UI and the API on port `8080`.

Key capabilities:

- Shorten any `http://` or `https://` URL into a 6-character base-62 code.
- Choose a custom alias such as `myalias`; duplicate aliases return `409 Conflict`.
- Redirect short URLs with `302 Found` and atomically increment `click_count`.
- Show click count and creation time through the stats endpoint.
- List all shortened URLs in the UI and open destinations in new browser tabs.
- Remove unwanted shortened URLs; deleted links stop redirecting immediately.
- Consistent JSON error responses with `error`, `message`, and `timestamp`.

## Installation

### Prerequisites

- Java 21
- Maven 3.9+ (or use the included `mvnw` / `mvnw.cmd` wrapper)
- PostgreSQL 14+ running locally (or any reachable PostgreSQL instance)
- Node.js 18+ / npm for running the frontend test suite or Vite dev server directly (Maven downloads its own Node toolchain for the production build)

### Steps

1. Clone the repository:

   ```bash
   git clone https://github.com/reddyjishnureddy005-source/url-shortener.git
   cd url-shortener
   ```

2. Create a PostgreSQL database and user. Example using `psql`:

   ```sql
   CREATE USER shortener WITH PASSWORD 'CHANGE_ME';
   CREATE DATABASE urlshortener OWNER shortener;
   ```

3. Create your local environment file and fill in real database credentials:

   ```bash
   cp .env.example .env
   ```

4. Start the application:

   ```bash
   mvn spring-boot:run
   ```

5. Open [http://localhost:8080](http://localhost:8080), shorten a URL, click **Visit**, then check the click counter in the list or via the stats endpoint.

The `urls` table is created/updated automatically by Hibernate (`spring.jpa.hibernate.ddl-auto: update`), so no manual migration step is required.

## Configuration

Configuration is read from environment variables or from a `.env` file in the project root. The `.env` file is ignored by Git. Real process environment variables take precedence over values in `.env`.

| Variable | Required | Default | Description |
|---|---|---|---|
| `POSTGRES_URL` | Yes | — | JDBC URL, for example `jdbc:postgresql://localhost:5432/urlshortener` |
| `POSTGRES_USER` | Yes | — | PostgreSQL username |
| `POSTGRES_PASSWORD` | Yes | — | PostgreSQL password |
| `SERVER_PORT` | No | `8080` | HTTP port Spring Boot listens on |

Example `.env`:

```dotenv
POSTGRES_URL=jdbc:postgresql://localhost:5432/urlshortener
POSTGRES_USER=shortener
POSTGRES_PASSWORD=CHANGE_ME
SERVER_PORT=8080
```

`src/main/resources/application.yml` references the database settings through `${POSTGRES_URL?}`, `${POSTGRES_USER?}`, and `${POSTGRES_PASSWORD?}` placeholders. `PostgresEnvPostProcessor` resolves those placeholders from the environment or from `.env`.

## Execution

### Production-style single-process run

```bash
mvn spring-boot:run
```

This Maven phase runs the `frontend-maven-plugin`, which installs Node, runs `npm install`, and runs `npm run build` in `frontend/`. Vite writes the production bundle to `src/main/resources/static/`, which Spring Boot serves alongside the API.

Then open [http://localhost:8080](http://localhost:8080).

### Frontend development mode (optional)

Start the backend first, then in another terminal:

```bash
cd frontend
npm install
npm run dev
```

Vite serves the UI at `http://localhost:5173` and proxies `/api` requests to `http://localhost:8080`.

### Manual smoke test

```bash
# Create a short URL with a custom alias
curl -X POST http://localhost:8080/api/v1/shorten \
  -H "Content-Type: application/json" \
  -d '{"originalUrl":"https://example.com","customAlias":"demo"}'

# Follow the redirect
curl -i http://localhost:8080/demo

# Verify the click count was incremented
curl http://localhost:8080/api/v1/stats/demo
```

Expected stats after one redirect: `{"clickCount":1,"createdAt":"..."}`.

## Testing

### Backend tests

```bash
mvn test
```

- Framework: JUnit 5, Mockito, Spring Boot Test, `@DataJpaTest` with in-memory H2.
- Service unit tests cover URL validation, shortening, alias conflicts, redirect/click increment, stats, listing, and deletion.
- Repository tests cover persistence, atomic click-count updates, and unique constraints.
- JaCoCo enforces at least **80% line coverage** for the service package; the report is generated at `target/site/jacoco/index.html`.

Current suite: **25 backend tests**.

### Frontend tests

```bash
cd frontend
npm install
npm test
```

- Framework: Vitest, jsdom, React Testing Library, and `@testing-library/user-event`.
- `ShortenForm` tests cover rendering, mocked API submission, validation errors, backend errors, and loading state.
- `UrlList` tests cover mock data rendering, URL truncation, click pluralization, new-tab Visit links, Remove callbacks, and empty states.

Current suite: **12 frontend tests**.

## Architecture

```text
url-shortener/
├── frontend/                         React + Vite + Tailwind CSS app
│   ├── src/components/ShortenForm.jsx
│   ├── src/components/UrlList.jsx
│   ├── src/api.js                    Axios wrapper (/api)
│   ├── src/App.jsx
│   └── __tests__/                    Vitest + RTL tests
├── src/main/java/com/example/urlshortener/
│   ├── UrlShortenerApplication.java
│   ├── PostgresEnvPostProcessor.java Environment / .env loader
│   ├── controller/ShortUrlController.java
│   ├── service/ShortUrlService.java
│   ├── repository/UrlRepository.java
│   ├── model/UrlEntity.java
│   ├── dto/UrlStatsDto.java, UrlSummaryDto.java
│   └── config/GlobalExceptionHandler.java
├── src/main/resources/
│   ├── application.yml
│   ├── META-INF/spring.factories
│   └── static/                       Vite build output (gitignored)
├── src/test/java/...                 Backend tests
└── pom.xml                           Maven + frontend-maven-plugin + JaCoCo
```

### Request flow

1. `POST /api/v1/shorten` hits `ShortUrlController`, which validates the URL through `ShortUrlService.validateUrl`. The service creates a `UrlEntity` and persists it through `UrlRepository` using Spring Data JPA. A unique-constraint violation on a custom alias becomes `409 duplicate_alias`.
2. `GET /{shortCode}` reads the entity, runs the atomic JPQL update `UPDATE UrlEntity u SET u.clickCount = u.clickCount + 1 WHERE u.shortCode = :code` inside a transaction, and returns a `302` response with the original URL in `Location`.
3. `GET /api/v1/stats/{shortCode}` returns `{ clickCount, createdAt }`; `GET /api/v1/urls` returns all summaries; `DELETE /api/v1/urls/{shortCode}` removes a link.
4. `GlobalExceptionHandler` converts domain and framework exceptions into consistent JSON responses (`error`, `message`, `timestamp`).
5. The React app calls the API through Axios (`baseURL: '/api'`), keeps the list refreshed, opens Visit links in new tabs, and removes cards after deletion.

### Database schema (`urls`)

| Column | Type | Notes |
|---|---|---|
| `id` | `BIGINT` | Primary key, generated identity |
| `original_url` | `VARCHAR(2000)` | Required, validated `http://` / `https://` URL |
| `short_code` | `VARCHAR(64)` | Required, unique; 6-char code or custom alias |
| `custom_alias` | `TEXT` | Nullable, unique |
| `click_count` | `BIGINT` | Defaults to `0`, incremented atomically on redirect |
| `created_at` | `TIMESTAMP` | Creation time, returned as ISO-8601 UTC |

## API Endpoints

All `/api/v1` endpoints accept and return JSON. Errors use the shape:

```json
{
  "error": "short_not_found",
  "message": "The short code 'xxxx' was not found.",
  "timestamp": "2025-03-15T10:23:45Z"
}
```

| Method | Endpoint | Description | Request Body | Success Response | Error Responses |
|---|---|---|---|---|---|
| `POST` | `/api/v1/shorten` | Shorten a URL, optionally with a custom alias | `{"originalUrl":"https://example.com","customAlias":"myalias"}` (`customAlias` optional) | `200 OK` — `{"shortUrl":"http://localhost:8080/myalias","shortCode":"myalias","createdAt":"2025-01-01T12:00:00Z"}` | `400 invalid_url`, `409 duplicate_alias` |
| `GET` | `/{shortCode}` | Redirect to the original URL and increment the click count | — | `302 Found` with `Location: <originalUrl>` | `404 short_not_found` |
| `GET` | `/api/v1/stats/{shortCode}` | Get click count and creation timestamp for a short code | — | `200 OK` — `{"clickCount":42,"createdAt":"2025-01-01T12:00:00Z"}` | `404 short_not_found` |
| `GET` | `/api/v1/urls` | List all shortened URLs | — | `200 OK` — array of `{"shortCode","originalUrl","clickCount","createdAt"}` | — |
| `DELETE` | `/api/v1/urls/{shortCode}` | Delete a shortened URL so it no longer redirects | — | `204 No Content` | `404 short_not_found` |
| `GET` | `/` | Serve the React frontend (static `index.html`) | — | `200 OK` — HTML | `404 not_found` for missing static resources |

### Request / response examples

Create a short URL:

```http
POST /api/v1/shorten
Content-Type: application/json

{"originalUrl":"https://example.com/very/long/path"}
```

```json
{
  "shortUrl": "http://localhost:8080/abc123",
  "shortCode": "abc123",
  "createdAt": "2025-01-01T12:00:00Z"
}
```

Duplicate alias error (`409 Conflict`):

```json
{
  "error": "duplicate_alias",
  "message": "The alias 'myalias' is already taken.",
  "timestamp": "2025-01-01T12:00:00Z"
}
```

Invalid URL error (`400 Bad Request`):

```json
{
  "error": "invalid_url",
  "message": "URL must start with http:// or https://",
  "timestamp": "2025-01-01T12:00:00Z"
}
```
