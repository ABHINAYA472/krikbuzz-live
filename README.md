
# Krikbuzz Live — Beyond the Score

A real-time cricket match centre with live ball-by-ball updates, predictions, leaderboard, fan chat and AI-powered features.

## Live Application

- Frontend: https://krikbuzz-lively-frontend.onrender.com
- Backend: https://krikbuzz-live-wa7y.onrender.com
- Health: https://krikbuzz-live-wa7y.onrender.com/api/health

## Technology Stack

- Frontend: React, Vite
- Backend: Java 21, Spring Boot
- Database: PostgreSQL
- Authentication: Spring Security, JWT
- Realtime: WebSocket
- AI: Google Gemini API
- Deployment: Render

## Features and Implementation Status

| Feature | Status |
|---|---|
| Fan signup and login | Implemented |
| Admin and fan roles | Implemented |
| Live demo match | Implemented |
| Ball simulator | Implemented |
| Persistent ball-by-ball history | Implemented |
| WebSocket live updates and replay | Implemented |
| Live scoreboard | Implemented |
| Over predictions | Implemented |
| Prediction scoring and leaderboard | Implemented |
| Fan chat | Implemented |
| Chat rate limiting | Implemented |
| AI chat moderation | Implemented with local fallback |
| AI ball commentary | Integrated with fallback |
| Ask Krik | Implemented with database score fallback |
| Redis multi-instance fan-out | Not implemented |

## Local Setup

### Prerequisites

- Java 21+
- Maven 3.9+
- Node.js 20+
- PostgreSQL

### 1. Clone the repository

```bash
git clone https://github.com/ABHINAYA472/krikbuzz-live.git
cd krikbuzz-live
```

### 2. Configure environment

Copy `.env.example` to `.env` and configure the required values.

Never commit `.env` or real credentials.

Spring Boot does not automatically load a plain `.env` file. Export the required variables in your terminal or configure them in your IDE.

### 3. Start PostgreSQL

```bash
docker compose up -d postgres
```

### 4. Start the backend

```bash
cd backend
mvn spring-boot:run
```

Backend default: http://localhost:8080

### 5. Start the frontend

Open another terminal:

```bash
cd frontend
npm install
npm run dev
```

Frontend default: http://localhost:5173

## API Endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/health` | Health check |
| POST | `/api/auth/signup` | Fan registration |
| POST | `/api/auth/login` | Login |
| GET | `/api/matches` | Match listing |
| GET | `/api/matches/{id}/balls?since={seq}` | Ball history and replay |
| POST | `/api/matches/{id}/predictions` | Submit prediction |
| GET | `/api/matches/{id}/leaderboard` | Prediction leaderboard |
| POST | `/api/matches/{id}/chat` | Send chat message |
| GET | `/api/matches/{id}/chat` | Retrieve chat messages |
| POST | `/api/matches/{id}/ask` | Ask Krik |
|POST | `/api/matches/:id/simulate` | Admin-only manual ball simulation

### WebSocket

```text
/ws?matchId=<id>&since=<seq>
```

Ball events use increasing sequence numbers. Reconnection uses the last received sequence to retrieve missed events.

Authenticated requests use:

```text
Authorization: Bearer <token>
```

## Security

- Passwords are stored as BCrypt hashes.
- JWT authentication protects secured endpoints.
- FAN and ADMIN roles are enforced on the backend.
- New signups receive the FAN role.
- Admin account creation uses environment configuration.
- Secrets are excluded from Git using `.gitignore`.

## AI Features

- Gemini integration for ball commentary, Ask Krik and chat moderation.
- Match scores and prediction calculations use stored backend data.
- Ask Krik uses database-derived score information when Gemini is unavailable.
- Chat moderation has a local fallback when Gemini quota is exhausted.
- The local fallback is basic pattern-based moderation and is not equivalent to full AI moderation.

## Testing and Verification

Verified during development:

- Backend `mvn clean compile` — BUILD SUCCESS.
- Backend `mvn clean test` — BUILD SUCCESS.
- Frontend `npm run build` — successful production build.
- Live backend health endpoint — HTTP success.
- Live match listing and ball history — verified.
- Fan signup and login — verified.
- Admin and fan role restrictions — verified.
- Chat rate limiting and HTTP 422 moderation test — verified.
- Ask Krik score response matched the live scoreboard.

## Test Accounts

- Fan: create an account through the Sign Up page.
- Admin: configured using `ADMIN_EMAIL` and `ADMIN_PASSWORD`.
- No real passwords or API keys are included in this repository.

## AI Usage Log

ChatGPT was used for implementation planning, code assistance, debugging, testing guidance and documentation.

Gemini API is integrated into the application for AI-assisted features. Database-backed match facts remain the source of truth.

## Known Limitations

- Gemini free-tier quota can be exhausted.
- Local moderation fallback checks a limited set of patterns.
- Redis-based multi-instance WebSocket fan-out is not implemented.
- The application currently uses a demo match simulator.

## Repository

https://github.com/ABHINAYA472/krikbuzz-live
