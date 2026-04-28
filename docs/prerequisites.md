# Prerequisites & How to Run

## Required Tools

| Tool | Required Version |
|---|---|
| Java JDK | 21 |
| Maven | 3.9.x (or Maven Wrapper `mvnw`) |
| Node.js | 18+ |
| npm | bundled with Node |
| Docker Desktop (Windows) | latest stable |

Quick checks:

```powershell
java -version
mvn -v
node -v
npm -v
```

If `java` or `mvn` is not recognized, install/configure them first (or use the Maven Wrapper once available in this repo).

### Windows Docker setup

Install Docker Desktop from command line:

```powershell
winget install -e --id Docker.DockerDesktop
```

Alternative (Chocolatey):

```powershell
choco install docker-desktop -y
```

Then start Docker Desktop once and complete the initial setup.

### Windows Maven setup (if `mvn` is not recognized)

1. Set `MAVEN_HOME` to your Maven folder (example: `D:\Workspaces\_Java\apache-maven-3.9.15`).
2. Add `%MAVEN_HOME%\bin` to your user or system `Path`.
3. Open a new terminal and verify:

```powershell
mvn -v
```

If it works in a new terminal but not in an old one, close and reopen the old terminal session.

Fallback (without PATH), run Maven via full path:

```powershell
Set-Location "src\backend"
& "D:\Workspaces\_Java\apache-maven-3.9.15\bin\mvn.cmd" spring-boot:run
```

---

## Running the Backend

```powershell
Set-Location "src\backend"
mvn spring-boot:run
```

Alternative (if Maven Wrapper is present):

```powershell
Set-Location "src\backend"
.\mvnw.cmd spring-boot:run
```

Backend starts on **http://localhost:5400**.

OpenAPI docs (after backend start):
- Swagger UI: `http://localhost:5400/swagger-ui/index.html`
- JSON spec: `http://localhost:5400/v3/api-docs`

---

## Running the Frontend

```powershell
Set-Location "src\frontend"
npm install      # only needed first time or after pulling new deps
npm run start
```

Frontend starts on **http://localhost:4200**.  
API calls to `/api/*` are proxied to `http://localhost:5400` via `proxy.conf.json`.
Example full API URL from the frontend: `http://localhost:4200/api?amount=2&category=9` (proxied to `http://localhost:5400/api?amount=2&category=9`).

---

## Run Both with Docker

From repo root:

```powershell
docker compose up --build -d
```

Check logs:

```powershell
docker compose logs -f
```

Stop everything:

```powershell
docker compose down
```

Services:

- Frontend: `http://localhost:4200`
- Backend API: `http://localhost:5400`
- Backend Swagger UI: `http://localhost:5400/swagger-ui/index.html`
- Backend OpenAPI JSON: `http://localhost:5400/v3/api-docs`

---

## Demo Users

Seeded on first boot. Only created if the `users` table is empty.

| Email | Password | Role |
|---|---|---|
| `viewer@trivia.local` | `viewer123` | VIEWER |
| `editor@trivia.local` | `editor123` | EDITOR |
| `admin@trivia.local` | `admin123` | ADMIN |

---

## Notes

- SQLite DB file is `src/backend/trivia.db`. Hibernate uses `ddl-auto=update`, so existing data is preserved across restarts.
- Start the **backend first**; the frontend expects API availability on port `5400`.
- Spring Boot DevTools is on the classpath, so backend class changes trigger reload.
