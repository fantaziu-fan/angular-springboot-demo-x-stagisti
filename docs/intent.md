# Intent — opentrivia-angular-springboot-min

## Cosa

SPA Angular + REST API Spring Boot che replicano le API pubbliche di OpenTriviaDB (questionari, categorie, token di sessione), con l'aggiunta di autenticazione JWT via cookie e pannello di amministrazione.

## Perche

Esercizio pratico di architettura vertical slice e JWT auth su una coppia FE+BE separata (Angular 17 standalone + Spring Boot 3 / Java 21). Il progetto ripercorre un problema noto (OpenTriviaDB API) per concentrarsi sull'architettura, non sulla logica di dominio.

## Criteri di Successo

- **Compatibilita API**: Le API pubbliche rispettano il contratto OpenTriviaDB (path senza `.php`, stessa struttura JSON di risposta).
- **Auth JWT via cookie**: Access token in cookie JS-readable (15 min), refresh token in cookie `httpOnly` (7 giorni). Niente `localStorage`.
- **Ruoli applicati**: `viewer` / `editor` / `admin` enforced sul BE (Security config, annotazioni `@PreAuthorize`) e sul FE (route guard + hide, non solo disable).
- **Seeding automatico**: Al primo avvio, se le tabelle sono vuote, il DB viene popolato da `seed.json` (domande + categorie) e da utenti hardcoded (uno per ruolo).
- **No CDN esterni**: Tutto il CSS e il JS Angular e bundled. Nessun link a CDN in `index.html`.
- **CORS con credentials**: `allowedOriginPatterns` con `localhost:*`, `allowCredentials = true`, nessun wildcard `*`.
