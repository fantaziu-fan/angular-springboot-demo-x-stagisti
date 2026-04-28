X_FILES: v1

# README.md — opentrivia-angular-springboot

## Progetto

Replica delle API OpenTriviaDB con Angular SPA + Spring Boot REST API.
Scopo: esercizio di architettura vertical slice e JWT auth su coppia FE+BE separata.

## Stack

| Componente | Tecnologia |
|---|---|
| Backend | Spring Boot 3.2.x, Java 21, Maven |
| Frontend | Angular 17+, standalone components, no modules |
| Database | SQLite (`trivia.db`) — Hibernate community dialect |
| Auth | JJWT 0.12.x, HS256, cookie-based (no localStorage) |
| Password hashing | BCrypt |

## Porte

| Servizio | Porta |
|---|---|
| Backend (Spring Boot) | `5400` |
| Frontend (Angular dev server) | `4200` |

## Struttura

```
src/
  backend/   <- Spring Boot root (pom.xml qui)
  frontend/  <- Angular root (angular.json, package.json qui)
docs/
  intent.md
  architecture.md
  roadmap.md
  prerequisites.md
  schema.md
seed.json        <- dati iniziali per il seeding del DB
```

## Ruoli del team (agenti Claude)

| Ruolo | Responsabilita |
|---|---|
| Nick (orchestratore) | Coordina, scrive chronicle.md, gestisce roadmap e task |
| Stark (architetto) | Struttura, pattern, stack choices — questo file |
| Wick (developer) | Implementazione feature, test |
| Alfred (PM) | Roadmap, backlog, criteri di accettazione |

## Convenzioni chiave

### Backend

- Root package: `com.trivia`
- Struttura: `core/` (infra cross-cutting) + `features/` (vertical slices)
- Ogni feature: Controller + Service + Repository + Entity nello stesso package
- Nessun import tra feature sorelle — solo `feature -> core`
- Controller del backoffice in `features/backoffice/BackofficeController` (unico controller per auth)
- Errori: sempre via `GlobalExceptionHandler` — formato `{ status, error, message }`
- CORS: `CorsConfig` bean, non `application.properties`, `allowCredentials=true`

### Frontend

- Componenti standalone (no NgModule)
- CSS: unico file `src/styles.css` — nessun CSS per-componente
- API calls: solo tramite servizi in `core/api/`
- Auth state: `core/auth/AuthService` — nessun accesso diretto ai cookie dalle feature
- Routing: lazy loading per ogni feature, guard in `core/auth/AuthGuard`
- No CDN esterni in `index.html`

### Auth

- Access token: cookie JS-readable `access_token`, 15 min
- Refresh token: cookie `HttpOnly` `refresh_token`, 7 giorni
- Ruoli: `VIEWER`, `EDITOR`, `ADMIN` — applicati sia sul BE (`@PreAuthorize`) che sul FE (guard + hide)

### Git

- Branch per feature: `feature/<nome>`
- Branch infra (config, security, db): `infra/<nome>`
- File condivisi ad alto conflitto (`SecurityConfig`, `app.routes.ts`, `styles.css`): modificare su branch dedicato, merge rapido
- `application.properties` e `seed.json`: non toccare da branch feature

## Come avviare (sviluppo locale)

```bash
# Backend
cd src/backend
mvn spring-boot:run

# Frontend
cd src/frontend
npm install
ng serve
```

Il proxy Angular (`proxy.conf.json`) redirige `/api` -> `http://localhost:5400`.
