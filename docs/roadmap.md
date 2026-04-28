# Roadmap — opentrivia-angular-springboot-min

## Phase 1 — Foundation

**Obiettivo:** Costruire l'infrastruttura core che tutte le feature richiedono. Nessuna feature parallela parte finche questa fase non e completata e mergeata su main.

**Output atteso:**
- BE: SecurityConfig, CorsConfig, JwtUtil, JwtFilter, JwtAuthenticationEntryPoint, GlobalExceptionHandler, eccezioni custom base, DatabaseSeeder, User entity, Role enum, UsersRepository, UsersService, UsersController
- FE: AuthService, AuthGuard, AuthInterceptor, tutti i servizi API HTTP, shared components base, routing e providers configurati

**Tasks:** T01, T02, T03, T04 (BE — in sequenza) + T09, T10, T11, T12 (FE — in sequenza, dopo BE)

**Criteri di completamento:**
- Il BE si avvia, popola il DB dal seed.json, espone /admin/users protetto
- Il FE compila, routing lazy funzionante, AuthGuard redirige su /login se non autenticato
- Nessuna feature verticale ancora presente — solo infrastruttura

---

## Phase 2 — Parallel Features

**Obiettivo:** Costruire tutte le feature verticali in parallelo su branch separati. Ogni feature e indipendente e non tocca file di un'altra feature. I file condivisi (app.routes.ts, styles.css, GlobalExceptionHandler) vengono toccati solo al merge finale di ogni branch.

**Batch 1 — BE Features (parallelizzabili tra loro, partono dopo Foundation BE):**

| Feature | Tasks | Note |
|---|---|---|
| F01: backoffice-be | T05 | Dipende da T04 (User entity gia presente) |
| F02: categories-be | T06 | Standalone |
| F03: questions-be | T07 | Standalone |
| F04: tokens-be | T08 | Standalone |

**Batch 2 — FE Features (parallelizzabili tra loro, partono dopo Foundation FE):**

| Feature | Tasks | Note |
|---|---|---|
| F05: backoffice-fe | T13 | Login + register pages |
| F06: dashboard-fe | T14 | Stats home page |
| F07: browse-fe | T15 | Tabella filtrabile + dettaglio |
| F08: editor-fe | T16 | Form creazione domanda |
| F09: explorer-fe | T17 | UI per /api con params |
| F10: users-fe | T18 | Gestione utenti admin |

**Criteri di completamento:**
- Ogni feature mergeata su main con route registrata, guard applicato, chiamate API funzionanti
- Nessuna regressione su feature gia presenti

---

## Phase 3 — QA

**Obiettivo:** Validare la conformita dell'implementazione rispetto al contratto API definito in architecture.md e al comportamento atteso del DB documentato in schema.md.

**Output atteso:**
- Tutti gli endpoint pubblici verificati manualmente o con test
- Auth flow completo verificato: login, cookie, refresh, logout, guard FE
- Seeding verificato: 23 categorie, domande presenti, 3 utenti hardcoded
- Enum lowercase verificati in DB (viewer/editor/admin, multiple/boolean, easy/medium/hard)
- Edge case verificati: lista servedIds vuota, token scaduto, ruolo insufficiente

**Criteri di completamento:**
- Nessun endpoint restituisce shape non conforme alla specifica
- FE non mostra route inaccessibili per il ruolo corrente

---

## Phase 4 — DevOps

**Obiettivo:** Containerizzazione del progetto per deployment riproducibile.

**Output atteso:**
- Dockerfile per BE (Spring Boot jar)
- Dockerfile per FE (Angular build servita da nginx o node)
- docker-compose.yml che orchestra BE + FE con porte corrette (5400, 4200)
- seed.json montato o incluso nell'immagine BE

**Criteri di completamento:**
- `docker compose up` porta l'applicazione funzionante senza configurazione manuale
- trivia.db persiste su volume Docker tra i restart

---

## Phase 5 — Final Review

**Obiettivo:** Revisione architetturale finale. Verificare che nessuna delle regole di isolamento sia stata violata e che il codice sia allineato alle decisioni documentate.

**Output atteso:**
- Verifica isolation rules: nessun import feature->feature, nessun import core->feature
- Verifica enum converter custom presenti e funzionanti (lowercase in DB)
- Verifica che password non escano nelle response (DTO espliciti)
- Verifica che NOT IN su lista vuota sia gestito in-app prima della query
- Revisione CORS e cookie flags (SameSite, HttpOnly sul refresh token)

**Criteri di completamento:**
- Nessuna violazione architetturale rilevata
- Documentazione aggiornata se decisioni sono cambiate durante lo sviluppo
