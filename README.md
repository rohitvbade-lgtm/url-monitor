# URL Monitor MVP

Strict-MVP uptime monitor with a Spring Boot backend, PostgreSQL persistence, Angular dashboard, and Docker Compose orchestration.

Open the repository root as the project workspace. The root `pom.xml` aggregates the backend Maven module, while `docker compose up --build` from the root starts the full stack.

## One-line setup

```bash
docker compose up --build
```

## Local URLs and ports

- Frontend dashboard: `http://localhost:4200`
- Backend API: `http://localhost:8080/api/urls`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- PostgreSQL: `localhost:5432`

## What is included

- `backend/`: Java 21, Spring Boot 3, Spring Data JPA, Flyway, PostgreSQL
- `frontend/`: Angular dashboard with polling-based live refresh
- `docker-compose.yml`: PostgreSQL + backend + frontend
- `AI_LOG.md`: AI collaboration record for the assignment

## Verification steps

1. Start the full stack:

   ```bash
   docker compose up --build
   ```

2. Open the dashboard at `http://localhost:4200`.

3. Add a healthy URL:

   - `https://example.com`

4. Add an intentionally broken URL:

   - `http://invalid.localhost.test`
   - or `http://localhost:9999`

5. Trigger checks:

   - Click `Check now` in the dashboard for both URLs, or
   - Wait for the scheduled checker to run every 60 seconds.

6. Expected result:

   - `https://example.com` should show `UP` with a response time and last checked timestamp.
   - `http://invalid.localhost.test` or `http://localhost:9999` should show `DOWN` with the latest failure recorded in history.

## API overview

### `POST /api/urls`

Register a URL and immediately run its first health check.

Request body:

```json
{
  "url": "https://example.com"
}
```

### `GET /api/urls`

List all active monitored URLs with the latest health check snapshot.

### `GET /api/urls/{id}/history`

Return recent health check history for the selected monitored URL.

Query parameters:

- `cursor` optional, pass the `nextCursor` from the previous response to fetch the next page

Page size:

- Fixed at `10` items per response

Response shape:

```json
{
  "items": [
    {
      "id": 42,
      "statusCode": 200,
      "responseTimeMs": 183,
      "up": true,
      "errorMessage": null,
      "checkedAt": "2026-07-05T03:15:00Z"
    }
  ],
  "nextCursor": "2026-07-05T03:15:00Z|42"
}
```

### `DELETE /api/urls/{id}`

Deactivate a monitored URL and remove it from the active dashboard list.

### `POST /api/urls/{id}/check-now`

Run a manual health check immediately and return the refreshed latest status.

## Backend behavior

- Scheduler runs every `60s`
- Checks active URLs in parallel using a bounded Spring `ThreadPoolTaskExecutor`
- Uses explicit HTTP connect and request timeouts
- Treats `2xx` and `3xx` as `UP`
- Treats `4xx`, `5xx`, DNS failures, invalid hosts, SSL errors, timeouts, and connection failures as `DOWN`
- Stores every individual check result in `health_checks`
- Rejects duplicate active URLs

## Local development shortcuts

Backend:

```bash
cd backend
./mvnw spring-boot:run
```

Frontend:

```bash
cd frontend
npm install
npm start
```

## Deployment sketch

Lightweight AWS deployment for this MVP:

- Angular static build hosted in `S3`
- `CloudFront` in front of the static frontend
- Spring Boot container deployed to `ECS Fargate`
- `Application Load Balancer` routing `/api/*` to the backend service
- `Amazon RDS for PostgreSQL` for persistent storage
- One small private VPC with public subnets for ALB and private subnets for ECS/RDS

This keeps the topology simple and close to the local architecture without adding auth, Redis, Kubernetes, or alerting infrastructure that the assignment does not require.
