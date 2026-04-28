# Database Schema — opentrivia-angular-springboot-min

## 1. DDL completo (SQLite)

```sql
CREATE TABLE IF NOT EXISTS categories (
  id   INTEGER PRIMARY KEY,
  name TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS questions (
  id                INTEGER PRIMARY KEY AUTOINCREMENT,
  category_id       INTEGER NOT NULL REFERENCES categories(id),
  type              TEXT NOT NULL CHECK(type IN ('multiple', 'boolean')),
  difficulty        TEXT NOT NULL CHECK(difficulty IN ('easy', 'medium', 'hard')),
  question          TEXT NOT NULL,
  correct_answer    TEXT NOT NULL,
  incorrect_answers TEXT NOT NULL  -- stored as JSON array string
);

CREATE TABLE IF NOT EXISTS tokens (
  token      TEXT PRIMARY KEY,
  served_ids TEXT    NOT NULL DEFAULT '[]',
  created_at INTEGER NOT NULL,
  last_used  INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS users (
  id         INTEGER PRIMARY KEY AUTOINCREMENT,
  email      TEXT    NOT NULL UNIQUE,
  password   TEXT    NOT NULL,  -- bcrypt hash
  role       TEXT    NOT NULL CHECK(role IN ('viewer', 'editor', 'admin')),
  created_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS refresh_tokens (
  token      TEXT    PRIMARY KEY,
  user_id    INTEGER NOT NULL REFERENCES users(id),
  expires_at INTEGER NOT NULL,
  created_at INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_questions_category   ON questions(category_id);
CREATE INDEX IF NOT EXISTS idx_questions_difficulty ON questions(difficulty);
CREATE INDEX IF NOT EXISTS idx_questions_type       ON questions(type);
```

### Note DDL

- `categories.id` non usa AUTOINCREMENT: i valori vengono dalla sorgente dati (Open Trivia DB), che usa ID espliciti numerici (9-32, con gap intenzionali dove mancano categorie). Inserire direttamente il valore `category_id` dal seed.
- `tokens.token` e `refresh_tokens.token`: la chiave primaria e la stringa JWT/UUID stessa — nessun surrogate key necessario.
- `questions.incorrect_answers`: stringa TEXT contenente un array JSON (`["A","B","C"]` per `multiple`, `["True"]` o `["False"]` per `boolean`). Non normalizzare — il lookup e sempre per question completa, mai per singola risposta errata.
- `users.password`: solo hash bcrypt, mai plaintext.

---

## 2. Entita JPA — Linee guida

### `Category` (`features/categories/`)

| Aspetto | Dettaglio |
|---|---|
| Entity name | `Category` |
| Table | `categories` |
| PK | `@Id` su `Long id` — senza `@GeneratedValue`: l'ID viene dalla sorgente (Open Trivia DB) e deve essere preservato |
| Relazione | `@OneToMany(mappedBy = "category")` verso `Question` — lazy, non necessario salvo per conteggi |

Annotazioni significative:
- `@Id` senza `@GeneratedValue` — il seeder inserisce l'ID esplicito dal JSON.
- La relazione bidirezionale con `Question` e opzionale: se il conteggio per categoria si fa via query (`COUNT(*)` con `GROUP BY`), non serve navigarla dall'entity.

---

### `Question` (`features/questions/`)

| Aspetto | Dettaglio |
|---|---|
| Entity name | `Question` |
| Table | `questions` |
| PK | `@Id @GeneratedValue(strategy = GenerationType.IDENTITY)` su `Long id` |
| FK | `@ManyToOne(fetch = FetchType.LAZY)` + `@JoinColumn(name = "category_id")` verso `Category` |
| `type` | `@Enumerated(EnumType.STRING)` su un enum `QuestionType { MULTIPLE, BOOLEAN }` — la colonna contiene `"multiple"` / `"boolean"` in lowercase, quindi serve `@Column(name = "type")` + converter o mapping esplicito |
| `difficulty` | `@Enumerated(EnumType.STRING)` su enum `Difficulty { EASY, MEDIUM, HARD }` — stesso discorso sul lowercase |
| `incorrectAnswers` | `@Column(name = "incorrect_answers", columnDefinition = "TEXT")` mappato come `String` — parsing JSON in-app con `ObjectMapper` o simile. NON usare `@ElementCollection`. |

Avvertenza enum case: SQLite memorizza `"multiple"` e `"easy"` in minuscolo (dalla specifica e dal seed). Se l'enum Java usa `MULTIPLE` / `EASY`, il mapping `@Enumerated(EnumType.STRING)` scrivera lettere maiuscole. Due opzioni:
- Usare un `@Converter` custom che fa `.toLowerCase()` / `.toUpperCase()`.
- Definire i valori enum con un campo stringa esplicito e un `@JsonValue` / converter.

Soluzione consigliata: custom `AttributeConverter<QuestionType, String>` che converte `MULTIPLE` -> `"multiple"` e viceversa. Stessa cosa per `Difficulty`.

---

### `SessionToken` (`features/tokens/`)

| Aspetto | Dettaglio |
|---|---|
| Entity name | `SessionToken` |
| Table | `tokens` |
| PK | `@Id` su `String token` — nessun surrogate key |
| `servedIds` | `@Column(name = "served_ids", columnDefinition = "TEXT")` mappato come `String` — e una stringa JSON `"[1,3,42,...]"`. Parsing/serializzazione in-app. |
| `createdAt` | `Long` (epoch seconds) — `@Column(name = "created_at")` |
| `lastUsed` | `Long` (epoch seconds) — `@Column(name = "last_used")` |

Non usare `LocalDateTime` o `Instant` con colonne INTEGER: Hibernate non sa mappare automaticamente epoch seconds su INTEGER SQLite. Tenere come `Long` e fare la conversione in-app dove serve (`Instant.ofEpochSecond(lastUsed)`).

---

### `User` (`features/users/`)

| Aspetto | Dettaglio |
|---|---|
| Entity name | `User` |
| Table | `users` |
| PK | `@Id @GeneratedValue(strategy = GenerationType.IDENTITY)` su `Long id` |
| `email` | `@Column(unique = true, nullable = false)` |
| `password` | `@Column(nullable = false)` — solo bcrypt hash |
| `role` | `@Enumerated(EnumType.STRING)` su enum `Role { VIEWER, EDITOR, ADMIN }` — stessa problematica lowercase: il CHECK nel DDL usa `'viewer'`, `'editor'`, `'admin'`. Serve converter se si vuole mantenere la coerenza con i valori DDL. |
| `createdAt` | `Long` (epoch seconds) — `@Column(name = "created_at")` |

Avvertenza: `User` e un nome riservato in alcuni contesti SQL. Con SQLite non e un problema, ma se si volesse portare su PostgreSQL o H2 servirebbe `@Table(name = "users")` (gia presente nella specifica). Aggiungere l'annotazione esplicitamente.

L'enum `Role` e condiviso tra `features/users`, `features/backoffice/login` e `core/auth/JwtFilter`. Come indicato in `architecture.md`, va definito prima degli altri moduli che lo usano.

---

### `RefreshToken` (`features/backoffice/login/` o sotto `features/users/`)

| Aspetto | Dettaglio |
|---|---|
| Entity name | `RefreshToken` |
| Table | `refresh_tokens` |
| PK | `@Id` su `String token` — la stringa JWT stessa |
| `userId` | `@ManyToOne(fetch = FetchType.LAZY)` + `@JoinColumn(name = "user_id")` verso `User`, oppure solo `@Column(name = "user_id")` come `Long` se non si vuole navigare la relazione (consigliato: FK semplice, nessuna navigazione necessaria) |
| `expiresAt` | `Long` (epoch seconds) — `@Column(name = "expires_at")` |
| `createdAt` | `Long` (epoch seconds) — `@Column(name = "created_at")` |

---

## 3. Pattern di query — per feature

### Questions

Accesso principale: filtri multi-campo opzionali + randomizzazione + paginazione opzionale.

```sql
-- Query base (endpoint GET /api)
SELECT * FROM questions
WHERE
  (category_id = :categoryId OR :categoryId IS NULL)
  AND (difficulty = :difficulty OR :difficulty IS NULL)
  AND (type = :type OR :type IS NULL)
  AND id NOT IN (:servedIds)   -- se token presente; servedIds lista di Long
ORDER BY RANDOM()
LIMIT :amount;

-- Ricerca testuale (endpoint GET /admin/questions?q=)
SELECT * FROM questions
WHERE question LIKE '%' || :q || '%'
  AND (category_id = :categoryId OR :categoryId IS NULL)
  AND (difficulty = :difficulty OR :difficulty IS NULL)
  AND (type = :type OR :type IS NULL)
ORDER BY id
LIMIT :pageSize OFFSET :offset;
```

Considerazioni:
- `ORDER BY RANDOM()` non scala su milioni di righe, ma con il volume atteso (poche migliaia di domande) e accettabile su SQLite.
- La lista `served_ids` viene deserializzata dalla stringa JSON del token e passata come parametro lista alla query. Con Spring Data JPA usare `@Query` con `IN :servedIds`. Attenzione: se la lista e vuota, `NOT IN ()` e invalido SQL — gestire il caso empty list in-app (non aggiungere il predicato se la lista e vuota).
- Per il backoffice (`/admin/questions`) la paginazione e con `Pageable` di Spring Data — compatibile con SQLite tramite il dialect community.

---

### Categories

Accesso principale: lettura completa dell'elenco (nessun filtro), count per categoria.

```sql
-- Lista tutte le categorie
SELECT id, name FROM categories ORDER BY id;

-- Count domande per categoria (endpoint GET /api_count?category=)
SELECT COUNT(*) FROM questions WHERE category_id = :categoryId;

-- Count globale per tipo e difficolta (endpoint GET /api_count_global)
SELECT
  category_id,
  COUNT(*) AS total_question_count,
  SUM(CASE WHEN difficulty = 'easy' THEN 1 ELSE 0 END) AS easy_count,
  SUM(CASE WHEN difficulty = 'medium' THEN 1 ELSE 0 END) AS medium_count,
  SUM(CASE WHEN difficulty = 'hard' THEN 1 ELSE 0 END) AS hard_count
FROM questions
GROUP BY category_id;
```

Nessun indice aggiuntivo richiesto: la tabella categories sara piccola (23 righe nel seed) e la full scan e irrilevante.

---

### Tokens

Accesso principale: lookup per PK, update frequente, cleanup passivo.

```sql
-- Lookup (ogni richiesta GET /api con token)
SELECT * FROM tokens WHERE token = :token;

-- Update served_ids e last_used dopo aver servito una domanda
UPDATE tokens
SET served_ids = :newServedIds, last_used = :now
WHERE token = :token;

-- Cleanup token scaduti (da eseguire prima di rispondere a ogni /api)
-- La logica di scadenza e in-app: confrontare last_used con soglia configurabile
DELETE FROM tokens WHERE last_used < :expiryThreshold;
```

Nessun indice aggiuntivo: il token e PK, il lookup e O(log n).

Il campo `served_ids` cresce di un ID per ogni domanda servita. Con poche migliaia di domande, la stringa JSON non supera qualche KB — nessun problema per SQLite su TEXT.

---

### Users

Accesso principale: lookup per email (login), insert (register), list all (admin).

```sql
-- Login
SELECT * FROM users WHERE email = :email;

-- Register / seed insert
INSERT INTO users (email, password, role, created_at)
VALUES (:email, :bcryptHash, :role, :epochSeconds);

-- Admin list
SELECT id, email, role, created_at FROM users ORDER BY id;
-- password NON deve uscire nelle response — proiettare esplicitamente o usare DTO
```

Non e previsto DELETE su `users` nel contratto API. Non aggiungere endpoint senza rivalutare le implicazioni sui `refresh_tokens` (FK non cascaded).

---

### Refresh Tokens

Accesso principale: insert al login, lookup + delete al refresh, delete al logout, cleanup per scadenza.

```sql
-- Insert al login
INSERT INTO refresh_tokens (token, user_id, expires_at, created_at)
VALUES (:jwtString, :userId, :expiresAt, :now);

-- Lookup al refresh (POST /auth/refresh)
SELECT * FROM refresh_tokens WHERE token = :token;

-- Delete vecchio + insert nuovo (token rotation)
DELETE FROM refresh_tokens WHERE token = :oldToken;
INSERT INTO refresh_tokens (token, user_id, expires_at, created_at)
VALUES (:newToken, :userId, :newExpiresAt, :now);

-- Delete al logout
DELETE FROM refresh_tokens WHERE token = :token;

-- Cleanup scaduti (on-demand o schedulato)
DELETE FROM refresh_tokens WHERE expires_at < :now;
```

La rotazione (delete + insert) deve essere atomica. Con Spring `@Transactional` su SQLite in WAL mode non ci sono problemi — SQLite supporta transazioni serializzabili.

---

## 4. Seeding — analisi del seed.json

### Struttura del JSON

Il file e un array JSON flat di oggetti. Ogni oggetto ha esattamente i seguenti campi:

| Campo | Tipo JSON | Esempio |
|---|---|---|
| `category_id` | number (integer) | `9` |
| `category_name` | string | `"General Knowledge"` |
| `type` | string | `"multiple"` o `"boolean"` |
| `difficulty` | string | `"easy"`, `"medium"`, `"hard"` |
| `question` | string | testo della domanda |
| `correct_answer` | string | risposta corretta |
| `incorrect_answers` | array di stringhe | `["A","B","C"]` (3 elementi per `multiple`, 1 per `boolean`) |

Osservazioni critiche:
- `category_id` e **gia presente** in ogni record — non e necessario derivarlo o generarlo. Il seeder inserisce il valore cosi com'e nella tabella `categories`.
- `incorrect_answers` e un array JSON nel file sorgente. Al momento della persistenza va serializzato come stringa JSON (`"[\"A\",\"B\",\"C\"]"`) nella colonna TEXT.
- Non ci sono campi extra o varianti di struttura: la struttura e uniforme su tutti i record.

### Categorie presenti nel seed (23 categorie)

| ID | Nome |
|---|---|
| 9 | General Knowledge |
| 10 | Entertainment: Books |
| 11 | Entertainment: Film |
| 12 | Entertainment: Music |
| 14 | Entertainment: Television |
| 15 | Entertainment: Video Games |
| 16 | Entertainment: Board Games |
| 17 | Science & Nature |
| 18 | Science: Computers |
| 19 | Science: Mathematics |
| 20 | Mythology |
| 21 | Sports |
| 22 | Geography |
| 23 | History |
| 24 | Politics |
| 25 | Art |
| 26 | Celebrities |
| 27 | Animals |
| 28 | Vehicles |
| 29 | Entertainment: Comics |
| 31 | Entertainment: Japanese Anime & Manga |
| 32 | Entertainment: Cartoon & Animations |

Gli ID 13 e 30 non esistono nel seed — gap intenzionali della Open Trivia DB. La tabella `categories` avra quindi 23 righe, non 24.

### Strategia di import (DatabaseSeeder)

Il `DatabaseSeeder` (in `core/db/`) implementa `ApplicationRunner` e si esegue al boot. Logica raccomandata:

1. **Guard check**: `questionRepository.count() > 0` — se gia popolata, saltare il seeding delle domande.
2. **Caricamento seed.json**: leggere da classpath (`ClassPathResource`) o da filesystem locale. Il file va copiato in `src/main/resources/` al build (o configurato in `application.properties` con un path).
3. **Estrazione categorie uniche**: iterare il JSON array, raccogliere coppie `{id, name}` distinte in una `Map<Integer, String>`. Persistere ogni categoria con `categoryRepository.save(new Category(id, name))`. Usare `saveAll` su una lista per efficienza.
4. **Persistenza domande**: iterare di nuovo (o nella stessa passata) e per ogni record creare un'entity `Question`:
   - Assegnare `category` via `categoryRepository.getReferenceById(categoryId)` — evita N+1 select.
   - Serializzare `incorrect_answers` (lista Java) in stringa JSON prima di settare il campo.
   - Salvare in batch con `saveAll` (blocchi da 500-1000 per non saturare la memoria).
5. **Seeding utenti**: `userRepository.count() == 0` — se vuota, inserire i tre utenti hardcoded:

| Email | Password (plaintext) | Role |
|---|---|---|
| viewer@trivia.local | viewer123 | VIEWER |
| editor@trivia.local | editor123 | EDITOR |
| admin@trivia.local | admin123 | ADMIN |

Le password vanno hashate con BCrypt **al momento del seeding** (`passwordEncoder.encode("viewer123")`), non pre-hashate nel codice sorgente.

### Parsing `incorrect_answers` in-app

Al momento della lettura da DB, la stringa JSON va deserializzata in `List<String>` prima di costruire la response. Usare `ObjectMapper.readValue(incorrectAnswers, new TypeReference<List<String>>() {})` nel service layer o in un `@Converter` JPA dedicato.

---

## 5. Note SQLite + Hibernate

### Dialect

```
org.hibernate.community.dialect.SQLiteDialect
```

Dipendenza Maven richiesta: `io.github.willena:sqlite-jdbc` + `org.hibernate.orm:hibernate-community-dialects`. Verificare le versioni compatibili con Hibernate 6.x (incluso in Spring Boot 3.2.x).

### DDL auto

`spring.jpa.hibernate.ddl-auto=update` crea le tabelle se non esistono e aggiunge colonne mancanti. Non rimuove colonne o tabelle esistenti. Sufficiente per lo sviluppo e per il primo deploy.

### Limitazioni SQLite rilevanti

| Limitazione | Impatto sul progetto |
|---|---|
| `ALTER TABLE ADD COLUMN NOT NULL` senza DEFAULT non supportato | Qualsiasi colonna aggiunta in futuro deve avere un DEFAULT o essere nullable. Pianificare le migrazioni di conseguenza. |
| Nessun tipo BOOLEAN nativo | Il campo `type` con valore `"boolean"` e una stringa, non un flag booleano — nessun problema. Se in futuro servisse un campo booleano Java, mapparlo come `Integer` (0/1) o `TEXT` ("true"/"false"). |
| `INTEGER PRIMARY KEY` = alias per rowid | E equivalente a un autoincrement implicito. La keyword `AUTOINCREMENT` aggiunge il vincolo di non-riuso degli ID eliminati — usarla su `questions` e `users` come da specifica. Su `categories` non serve (ID espliciti). |
| Nessun supporto nativo per JSON | `incorrect_answers` e `served_ids` sono TEXT. SQLite >= 3.38 include funzioni JSON (`json_extract`, ecc.) ma il dialect Hibernate non le espone — parse in-app. |
| Concorrenza in write | SQLite serializza le write — non un problema per questo progetto (singolo nodo, carico basso). |

### Timestamp come Long

Usare `Instant.now().getEpochSecond()` in Java per produrre epoch seconds. Confronti di scadenza: `Instant.now().getEpochSecond() > token.getExpiresAt()`.

Non usare `@CreationTimestamp` o `@UpdateTimestamp` di Hibernate: questi si aspettano tipi `java.time.*` e su SQLite INTEGER non mappano correttamente. Popolare i campi timestamp esplicitamente nel service prima del save.

### Spring Data JPA + SQLite

`Pageable` funziona correttamente con il dialect community (genera `LIMIT ? OFFSET ?`). Non serve nessuna configurazione aggiuntiva per la paginazione.

Per le query con `IN :list` (token served_ids), assicurarsi di non passare mai una lista vuota al predicato `NOT IN` — SQLite lo accetta ma Spring/Hibernate potrebbe generare SQL non valido in alcuni casi. Gestire la lista vuota prima della query e saltare il predicato.
