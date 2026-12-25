# Krikbuzz Live — Architecture

## Day 1 architecture

```mermaid
flowchart TD
    Browser[React + Vite client]
    API[Spring Boot REST API]
    Security[Spring Security + JWT]
    Service[Application services]
    DB[(PostgreSQL)]
    Browser -->|HTTP + Bearer token| API
    API --> Security
    Security --> Service
    Service --> DB
```

## Planned realtime architecture

```mermaid
flowchart TD
    Client[50,000+ browser clients]
    LB[Load balancer / sticky WebSocket routing]
    A[Spring Boot instance A]
    B[Spring Boot instance B]
    Redis[(Redis Pub/Sub)]
    PG[(PostgreSQL event store)]
    Sim[Single logical demo simulator]
    Client --> LB
    LB --> A
    LB --> B
    Sim --> A
    A <--> Redis
    B <--> Redis
    A --> PG
    B --> PG
```

## Data model

- `users`: identity, password hash and server-enforced role (`FAN` or `ADMIN`).
- `matches`: match metadata and status.
- `balls`: immutable delivery events, unique by `(match_id, seq)`.
- `predictions`: one prediction per `(user_id, match_id, innings, over)`.
- `chat_messages`: persistent fan messages.
- `commentaries`: asynchronous AI commentary linked to a ball.

## Key trade-offs

1. **PostgreSQL is the source of truth.** Redis is a delivery/cache layer, not the durable ball history.
2. **Ball sequence numbers are monotonic per match.** Reconnect uses `since=<seq>` and replays stored events before live events.
3. **AI is off the critical path.** Ball persistence and WebSocket fan-out never wait for an LLM response.
4. **Grounded Q&A uses SQL-derived facts.** The LLM may phrase retrieved facts but cannot invent missing statistics.
5. **Horizontal fan-out:** Redis Pub/Sub distributes events between application instances. At higher scale, partition connections by match, apply backpressure, and consider a durable stream (Redis Streams/Kafka) for replay/consumer recovery.

## Security
- Passwords are BCrypt hashes.
- JWT is signed with a configurable secret.
- Roles are checked on the server.
- Secrets are supplied through environment variables.
