# Architecture — opentrivia-angular-springboot-min

## Stack

| Layer | Technology |
|---|---|
| Backend | Spring Boot 3.2.x, Java 21 |
| Frontend | Angular 17+, standalone components |
| Database | SQLite (`trivia.db` next to the jar) |
| Auth | JJWT 0.12.x (HS256), BCrypt |
| Build | Maven (BE), Angular CLI (FE) |

**Ports:** BE `5400` — FE `4200`

---

## Backend Structure

Root package: `com.trivia`

```
TriviaApplication.java          <- entry point (stays at root)
core/
  auth/        <- JwtUtil, JwtFilter, JwtAuthenticationEntryPoint, SecurityConfig, CorsConfig
  db/          <- DatabaseSeeder (ApplicationRunner)
  exceptions/  <- GlobalExceptionHandler (@ControllerAdvice), custom exceptions
  logging/     <- request logging
features/
  questions/                    <- QuestionsController, QuestionsService, Question, QuestionsRepository
  categories/                   <- CategoriesController, CategoriesService, Category, CategoriesRepository
  tokens/                       <- TokensController, TokensService, SessionToken, TokensRepository
  users/                        <- UsersController, UsersService, User, UsersRepository, Role (enum)
  backoffice/                   <- BackofficeController (single controller for /auth/*)
    login/                      <- LoginService, LoginRequest, LoginResponse
    register/                   <- RegisterService, RegisterRequest
```

## Frontend Structure

Root: `src/frontend/src/app/`

```
app.config.ts                   <- ApplicationConfig, providers (router, HttpClient, interceptors)
app.routes.ts                   <- top-level lazy routes + AuthGuard wiring
app.component.ts                <- shell (<router-outlet>)
core/
  auth/                         <- AuthGuard, AuthInterceptor, AuthService (token state)
  api/
    questions-api/              <- QuestionsApiService
    categories-api/             <- CategoriesApiService
    tokens-api/                 <- TokensApiService
    auth-api/                   <- AuthApiService (login, logout, refresh)
    users-api/                  <- UsersApiService
features/
  dashboard/                    <- home / quiz launcher
  browse/                       <- question browser (viewer+)
  editor/                       <- question CRUD (editor+)
  explorer/                     <- category explorer (viewer+)
  backoffice/                   <- login, register pages
  users/                        <- user management (admin only)
shared/
  components/                   <- reusable UI (buttons, modals, tables)
  index.ts                      <- barrel export
src/styles.css                  <- single global stylesheet (no per-component CSS)
```

---

## Architectural Pattern

Vertical slice: each feature owns its controller, service, repository, and entity. No horizontal layers.

```
Controller -> Service -> Repository -> Entity (JPA)
```

### Isolation Rules

| Import direction | Allowed |
|---|---|
| `feature/` -> `core/` | Yes |
| `feature/` -> `shared/` (FE only) | Yes |
| `child/` -> `parent/` | Yes |
| `feature/` -> sibling `feature/` | No — violation |
| `core/` -> `feature/` | No — violation |

---

## Auth Design

- **Access token**: JWT HS256, 15 min, stored in JS-readable cookie (`access_token`, `SameSite=Strict`, no `HttpOnly`)
- **Refresh token**: JWT HS256, 7 days, stored in `HttpOnly` cookie (`refresh_token`, `SameSite=Strict`)
- **Roles**: `VIEWER`, `EDITOR`, `ADMIN` stored as enum on `User` entity; included as claim in access token
- **Filter chain**: `JwtFilter` (extends `OncePerRequestFilter`) reads access token from cookie, validates, sets `SecurityContext`
- **Refresh endpoint**: `POST /api/auth/refresh` — reads `refresh_token` cookie, issues new access token
- **FE guard**: `AuthGuard` reads role from decoded access token cookie; hides routes, does not just disable them

---

## CORS

Configured in `CorsConfig` bean (not `application.properties`):
- `allowedOriginPatterns`: `http://localhost:*`
- `allowCredentials`: `true`
- `allowedMethods`: GET, POST, PUT, DELETE, OPTIONS
- No wildcard `*` (incompatible with `allowCredentials=true`)

---

## Database

- SQLite file: `trivia.db` at working directory (beside the jar in production)
- Dialect: `org.hibernate.community.dialect.SQLiteDialect`
- DDL: `spring.jpa.hibernate.ddl-auto=update` (creates tables on first run)
- BCrypt: `PasswordEncoder` bean in `SecurityConfig`

---

## Seeding

`DatabaseSeeder` implements `ApplicationRunner` and lives in `core/db/`.

On startup, if `questions` table is empty:
1. Reads `seed.json` from classpath (copied from project root at build time, or loaded from filesystem)
2. Persists all questions and categories
3. Creates three hardcoded users (one per role) if `users` table is empty

Seed data source: `seed.json` at project root (already present in repo).

---

## API Contract

### Endpoint pubblici (non autenticati)

| Method | Path | Description |
|---|---|---|
| GET | `/api` | Fetch questions (params: `amount`, `category`, `difficulty`, `type`, `token`, `encode`) |
| GET | `/api_category` | List all categories |
| GET | `/api_count` | Question count per category (param: `category={id}`) |
| GET | `/api_count_global` | Global question counts across all categories |
| GET | `/api_token` | Request or reset session token (param: `command=request` or `command=reset&token={t}`) |
| GET | `/v3/api-docs` | OpenAPI JSON schema for backend endpoints |
| GET | `/swagger-ui/index.html` | Interactive Swagger UI |

### Endpoint autenticati — Backoffice

| Method | Path | Auth | Description |
|---|---|---|---|
| POST | `/auth/login` | public | Login — sets access + refresh cookies |
| POST | `/auth/logout` | access token | Logout — clears cookies, invalidates refresh token |
| POST | `/auth/refresh` | refresh cookie | Issue new access token, rotate refresh token |
| POST | `/auth/register` | public | Create account with viewer role |

### Endpoint autenticati — Admin

| Method | Path | Min Role | Description |
|---|---|---|---|
| GET | `/admin/questions` | viewer | List questions (filtri: `category`, `difficulty`, `type`, `q`) |
| POST | `/admin/questions` | editor | Create question |
| PUT | `/admin/questions/{id}` | editor | Update question |
| DELETE | `/admin/questions/{id}` | admin | Delete question |
| POST | `/admin/import` | admin | Bulk import (OTB JSON format) |
| GET | `/admin/users` | admin | List all users |
| POST | `/admin/users` | admin | Create new user |

---

## Error Responses

All errors go through `GlobalExceptionHandler` (`@ControllerAdvice`):

```json
{
  "status": 401,
  "error": "Unauthorized",
  "message": "Invalid or expired token"
}
```

---

## Analisi Accoppiamento

### File/classi condivise trasversalmente

| Risorsa condivisa | Usata da |
|---|---|
| `SecurityConfig` | tutto il BE — ogni feature e vincolata dalla filter chain |
| `CorsConfig` | nessuna feature specifica, ma un errore blocca tutto il FE |
| `GlobalExceptionHandler` | tutte le feature — aggiungere eccezioni custom richiede modifica qui |
| `User` entity + `Role` enum | `features/users`, `features/backoffice/login`, `core/auth/JwtFilter` |
| `application.properties` (porte, JWT secret) | BE intero — conflitto garantito se toccat da due branch |
| `app.config.ts` (FE) | aggiungere interceptor o provider richiede modifica — conflitto frequente |
| `app.routes.ts` (FE) | ogni feature che aggiunge una route tocca questo file |
| `styles.css` (FE) | file unico — ogni feature che aggiunge stili globali lo tocca |

### Cosa puo essere costruito in parallelo (branch separati, zero conflitti)

- `features/questions` (BE) + `features/questions-api` (FE) — nessuna dipendenza da altre feature
- `features/categories` (BE) + `features/categories-api` (FE) — standalone, al massimo `Category` e referenziata da `Question` (FK), ma i file non si sovrappongono
- `features/tokens` (BE) + `features/tokens-api` (FE) — completamente isolata
- `features/explorer` (FE) — solo lettura categorie, non tocca nulla di condiviso oltre `app.routes.ts`
- `features/browse` (FE) — solo lettura domande, stesso discorso

### Cosa deve essere coordinato (stessi file, stessa config, stessa entity)

| Area critica | Motivo | Strategia |
|---|---|---|
| `User` entity + `Role` | condivisa da `backoffice/login`, `users`, `core/auth` | definirla per prima, su un branch dedicato, prima di iniziare le feature che la usano |
| `SecurityConfig` | toccare la filter chain mentre un'altra feature e in sviluppo causa regressioni di auth | un solo dev alla volta; merge frequente su main |
| `app.routes.ts` | ogni nuova feature aggiunge una rotta — merge conflict frequente | convenzione: ogni feature aggiunge la propria rotta in un unico commit finale, non durante lo sviluppo |
| `GlobalExceptionHandler` | aggiungere eccezioni domain-specific mentre un'altra feature e in review crea conflitti | raccogliere le eccezioni custom per feature, aggiungerle in batch |
| `application.properties` | variabili JWT, porta server — non toccare da branch feature | modificabile solo da branch `infra/*` |
| `styles.css` | file singolo — qualsiasi aggiunta di stile e un conflitto potenziale | convention: ogni dev aggiunge sotto la propria sezione commentata; review manuale al merge |
