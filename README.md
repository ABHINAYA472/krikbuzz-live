# Krikbuzz Live

A real-time cricket match centre with live ball events, fan predictions, chat and grounded AI features.

## Stack
- Frontend: React + Vite
- Backend: Java 21, Spring Boot 3, Spring Security, Spring Data JPA
- Database: PostgreSQL
- Realtime/cache: WebSocket + Redis (Phase 2)
- AI: Gemini (Phase 4)

## Current feature status
| Feature | Status |
|---|---|
| Health endpoint | Implemented |
| Signup/login with JWT | Implemented |
| Fan/admin roles | Implemented; admin bootstrap configured by environment |
| Match listing | Initial demo match endpoint implemented |
| Ball simulator and WebSocket replay | Planned for Day 2 |
| Predictions and leaderboard | Planned for Day 3 |
| Realtime chat and moderation | Planned for Day 3/4 |
| AI commentary and Ask Krik | Planned for Day 4 |
| Redis multi-instance fan-out | Planned for Day 5 |

## Prerequisites
- Java 21+
- Maven 3.9+
- Node.js 20+
- Docker Desktop (for PostgreSQL)

## Run locally

1. Copy `.env.example` to `.env` and update values. Docker Compose reads the root `.env`; Spring Boot does not automatically load a plain `.env` file, so export the backend variables in your terminal or configure them in your IDE run configuration.
2. Start PostgreSQL:

```bash
docker compose up -d postgres
```

3. Start backend:

```bash
cd backend
mvn spring-boot:run
```

Backend default: `http://localhost:8080`

4. Start frontend in another terminal:

```bash
cd frontend
npm install
npm run dev
```

Frontend default: `http://localhost:5173`

## Environment
The backend reads environment variables. See `.env.example`. Do not commit `.env`, API keys, JWT secrets, or real passwords.

## API contract implemented so far

- `GET /api/health` -> `{ "status": "ok" }`
- `POST /api/auth/signup` with `{ "email", "password", "name" }`
- `POST /api/auth/login` with `{ "email", "password" }`
- `GET /api/matches`

Authentication responses return `{ "token": "...", "user": {...} }`. Protected routes use `Authorization: Bearer <token>`.

## Test log
Day 1 scaffold created. Automated tests should be run locally with:

```bash
cd backend && mvn test
```

Record actual command output and date here after running tests. Do not claim tests passed until they have been executed.

## Test logins
No shared test password is committed. Create a fan account through signup. Configure both `ADMIN_EMAIL` and `ADMIN_PASSWORD` in the backend environment (password must be at least 12 characters); the backend creates that admin account on startup if it does not already exist. Never use the example credentials in production.

## AI usage log
- AI assistance is used for implementation planning, code drafting and documentation.
- Planned runtime AI: Gemini for ball commentary, Ask Krik answers and chat moderation.
- Match score, ball sequence, prediction scoring and statistical answers must remain deterministic backend/database logic. AI must not invent or authoritatively change match facts.

## Submission checklist
- [ ] Public repository with meaningful commits over the development period
- [ ] Secret scan of current files and Git history
- [ ] Live URL tested in an incognito window
- [ ] All required endpoints and WebSocket contract verified
- [ ] `ARCHITECTURE.md` updated with final diagram, data model and trade-offs
- [ ] README feature status and real test log updated
