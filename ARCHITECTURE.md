
# Krikbuzz Live — Architecture

## 1. Overview

Krikbuzz Live is a full-stack, event-driven cricket match centre.

It uses React for the frontend, Spring Boot for backend APIs, PostgreSQL for persistent storage, WebSockets for live updates, JWT for authentication and Gemini for AI-assisted features.

## 2. Architecture Diagram

```mermaid
flowchart TD
    A[Fan / Admin Browser] --> B[React + Vite Frontend]
    B --> C[Spring Boot REST API]
    B <-->|WebSocket| D[WebSocket Hub]
    C --> E[Spring Security + JWT]
    C --> F[Service Layer]
    F --> G[(PostgreSQL)]
    H[Ball Simulator] --> F
    F --> D
    F --> I[AI Services]
    I --> J[Google Gemini API]
    I --> K[Local Fallback]
```

## 3. Main Components

### Frontend
- React and Vite application.
- Displays live scoreboard and ball-by-ball updates.
- Provides signup, login and role-based screens.
- Supports predictions, leaderboard and fan chat.
- Includes Ask Krik for match-related questions.

### Backend
- Java 21 and Spring Boot.
- REST controllers handle authentication, matches, predictions, chat and questions.
- Service layer contains business logic.
- Spring Security and JWT protect authenticated operations.
- WebSocket hub distributes live ball events.

### Database
- PostgreSQL stores users, match balls, predictions and chat messages.
- Ball sequence numbers support ordered event history and replay.
- Database-backed match information is used for score calculations.

### AI Integration
- Gemini API supports commentary, chat moderation and Ask Krik.
- AI commentary is kept outside the critical ball-recording path.
- Ask Krik can answer score questions directly from stored match data.
- Chat moderation uses a limited local pattern-based fallback when Gemini is unavailable.

## 4. Data Model

```mermaid
erDiagram
    USERS ||--o{ PREDICTIONS : submits
    USERS ||--o{ CHAT_MESSAGES : sends
    MATCHES ||--o{ BALLS : contains
    MATCHES ||--o{ PREDICTIONS : receives
    MATCHES ||--o{ CHAT_MESSAGES : contains

    USERS {
        bigint id
        string email
        string password
        string name
        string role
    }

    MATCHES {
        string id
        string team1
        string team2
        string venue
        string status
        string format
    }

    BALLS {
        bigint id
        string match_id
        bigint seq
        int innings
        int match_cycle
        int over_number
        int ball_in_over
        int runs
        boolean wicket
        boolean legal_delivery
    }

    PREDICTIONS {
        bigint id
        bigint user_id
        string match_id
        int innings
        int over_number
        string bucket
        int points
    }

    CHAT_MESSAGES {
        bigint id
        string match_id
        bigint user_id
        string user_name
        string message
    }
```

## 5. Live Event Flow

1. The ball simulator generates a delivery.
2. The backend records the delivery in PostgreSQL.
3. Each delivery receives an increasing sequence number.
4. The WebSocket hub distributes the ball event to connected clients.
5. The frontend updates the scoreboard and ball feed.
6. Reconnecting clients request events after their last received sequence.

## 6. Prediction Flow

1. Fans submit a predicted runs bucket before an over begins.
2. The backend validates the prediction and prevents duplicate submissions.
3. The completed over's runs determine the actual bucket.
4. Exact prediction receives 10 points.
5. Adjacent bucket receives 3 points.
6. The leaderboard displays accumulated points.

## 7. Chat Flow

1. Authenticated fans submit messages.
2. The backend validates message length and rate limits.
3. Moderation checks the message before saving.
4. Unsafe messages are rejected with HTTP 422.
5. Accepted messages are stored in PostgreSQL.
6. Accepted messages are distributed to connected clients.

The rate limit is five messages per user in ten seconds.

When Gemini quota is unavailable, a limited local pattern-based moderation fallback is used. This fallback does not provide complete AI moderation coverage.

## 8. AI Design

AI requests are separated from core match-data processing.

- Commentary uses delivery information.
- Ask Krik uses stored match information for score questions.
- Gemini provides additional natural-language capabilities.
- Local fallback logic supports selected operations when Gemini quota is exhausted.

Stored match data remains the source of truth for scores.

## 9. Engineering Trade-offs

| Decision | Reason |
|---|---|
| PostgreSQL | Persistent and structured match data |
| Sequence numbers | Ordered ball history and replay |
| WebSockets | Real-time client updates |
| JWT | Stateless API authentication |
| Spring Security | Server-side role enforcement |
| Database score fallback | Score answers remain available during AI outages |
| Local moderation fallback | Chat remains available during Gemini quota exhaustion |
| Render deployment | Public frontend and backend hosting |

## 10. Current Limitations

- Redis-based multi-instance WebSocket fan-out is not implemented.
- Local moderation fallback is pattern-based and limited.
- Gemini free-tier quotas can restrict AI-powered operations.
- The current live match is a simulated demo match.

## 11. Future Improvements

- Redis pub/sub for multi-instance event distribution.
- Stronger moderation with a dedicated moderation provider.
- Push notifications for wickets.
- Offline Progressive Web App support.
- Voice-based Ask Krik.
- Additional real-world match data integrations.
