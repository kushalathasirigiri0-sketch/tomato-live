# Tomato Live

Backend for food order dispatch and live tracking, built with Spring Boot.

- Live app: https://tomato-live-e77s.onrender.com
- API docs: https://tomato-live-e77s.onrender.com/docs

## Tech
Spring Boot, Spring Security with JWT, Spring Data JPA, MySQL (local), PostgreSQL (live), SSE, Gemini API, Docker.

## Run locally
1. Install JDK 17 or later and MySQL.
2. Create the database: `CREATE DATABASE tomato_live;`
3. Set environment variables: `DB_PASSWORD`, `JWT_SECRET` (32+ characters), and optionally `GEMINI_API_KEY` and `EVAL_ENABLED=true`.
4. Run `TomatoLiveApplication`, then open http://localhost:8080/docs

## Main APIs
| Method and path | Who | Purpose |
|---|---|---|
| POST /api/auth/register, /api/auth/login | Anyone | Create account, get token |
| POST /api/eval/actors | Anyone, when enabled | Create test users |
| POST /api/orders | Customer | Place order (needs Idempotency-Key header) |
| GET /api/orders/{id} | People on the order | View order |
| POST /api/orders/{id}/status | Restaurant, rider, customer | Change status |
| POST /api/payments/webhook | Payment service | Signed payment event |
| POST /api/riders/{id}/location | Rider | Send location |
| GET /api/riders/{id}/offers | Rider | See offers |
| POST /api/riders/{id}/offers/{offerId}/accept | Rider | Accept offer |
| GET /api/orders/{id}/track | Customer | Live rider location (SSE) |
| GET /api/orders/{id}/eta | Customer | Estimated arrival |
| POST /api/orders/{id}/ask | Customer | Ask the AI about the order |
