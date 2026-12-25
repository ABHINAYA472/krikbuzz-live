# Day 1 — Foundation

## Implemented in this starter
- React + Vite responsive application shell.
- Spring Boot REST backend.
- PostgreSQL connection via Docker Compose.
- `GET /api/health` exact response contract.
- `POST /api/auth/signup` and `/api/auth/login`.
- BCrypt password hashing.
- JWT bearer authentication filter.
- Server-side FAN/ADMIN role model.
- Admin bootstrap runner (creates an ADMIN user when both admin environment variables are configured).
- `GET /api/matches` initial demo match response.
- Initial architecture and setup documentation.

## Next
- Add a proper persisted `matches` entity and repository.
- Add admin bootstrap runner.
- Add auth integration tests and error response tests.
- Implement ball simulator, event store and WebSocket replay.
