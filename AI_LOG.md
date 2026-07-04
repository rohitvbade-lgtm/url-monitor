# AI Collaboration Log

## AI tools used

- `Codex` in this session was the only AI coding assistant used to build the project.
- `ChatGPT` was not used separately outside this Codex session.
- No other AI assistants were used.

## Main prompt used

Primary working prompt for the repo:

```text
Read the assignment document carefully first. Then build a clean, working, full-stack uptime monitor application.

Goal:
Create a lightweight app where users can register URLs, the backend periodically checks them, stores each check result, and the frontend shows current UP/DOWN status with latest response time.

Tech stack to use:
- Backend: Java 21, Spring Boot 3, Spring Data JPA
- Database: PostgreSQL
- Frontend: Angular
- Local orchestration: Docker Compose
- Optional but preferred: Flyway, OpenAPI/Swagger, SSE for live updates

Keep this as a strict MVP.
Do not add authentication.
Do not add Kubernetes.
Do not add Redis.
Do not add complex alerting.
Do not over-engineer.
Prioritize clean, working, end-to-end execution.
Prefer readable code over clever abstractions.
```

## Working prompts used during implementation

These were the effective task prompts used inside the same Codex session while breaking the assignment into deliverables:

### Backend prompt

```text
Build a Spring Boot 3 backend in /backend with PostgreSQL, Flyway migrations, DTO-based REST APIs, global exception handling, bounded parallel scheduled checks every 60 seconds, and focused tests for the URL checking service.
```

### Frontend prompt

```text
Build a simple Angular dashboard in /frontend with an add URL form, monitored URL table, latest UP/DOWN status, response time, last checked timestamp, recent history panel, and periodic polling.
```

### Docker prompt

```text
Create Dockerfiles and docker-compose.yml so PostgreSQL, backend, and frontend can start together with docker compose up --build, and make the frontend talk to the backend cleanly inside the Docker network.
```

### Debugging prompt

```text
Run backend tests and packaging, run the Angular build, fix compile or dependency issues, and keep the implementation within strict MVP scope.
```

### README prompt

```text
Write a README with the one-line setup command, local ports, exact verification steps using one healthy URL and one broken URL, API overview, and a brief AWS deployment sketch.
```

## Course corrections

### 1. Angular package ranges caused a broken install

- Initial package ranges used broad `^20.0.0` Angular versions.
- `npm install` failed with peer dependency conflicts because different Angular packages resolved to different patch versions.
- Fix: pin all Angular packages and Angular build tooling to the same exact version (`20.3.25`).

### 2. Avoided unbounded parallel URL checks

- A naive first pass would have used `CompletableFuture` on the common pool with effectively unbounded concurrency.
- That is unnecessary even for an MVP and can become noisy or unstable.
- Fix: use a bounded Spring `ThreadPoolTaskExecutor` and run the scheduler against that executor.

### 3. Frontend container approach was simplified

- A dev-server-based Angular container would have worked, but it is heavier and less evaluator-friendly for a simple MVP.
- Fix: build static Angular assets and serve them with `nginx`, with `/api` proxied to the backend container.

### 4. The environment did not have direct PDF tooling

- The assignment PDF needed to be read first, but `pdftotext` and Python were not available.
- Fix: use `jshell` plus locally cached `pdfbox` jars from the Maven repository to extract the PDF text before implementation.

## Manual review and refactoring

What was manually reviewed or adjusted after AI-generated scaffolding:

- URL validation kept intentionally strict to `http` and `https`, requiring a host.
- API responses were kept as DTOs only; entities are not returned from controllers.
- Active URL duplication was enforced both at service level and with a PostgreSQL partial unique index.
- Backend boilerplate was reduced by adding `lombok` and related helper libraries where they improved readability without changing behavior.
- Scheduled checks are currently implemented with scheduler-based polling at 15-second intervals and were intentionally not expanded into alerting, retries, or distributed job infrastructure.
- Frontend polling was kept instead of SSE-based live updates to keep the implementation smaller and easier to verify.
- Pagination was added to the recent history list of health check items so the UI does not need to load the full history at once.
- Docker networking was set up so the browser uses the frontend container on `localhost:4200`, while `nginx` proxies `/api` requests to the backend service name inside Compose.

## What was verified in this environment

- Backend: `backend\\mvnw.cmd test`
- Backend packaging: `backend\\mvnw.cmd package`
- Frontend dependency install: `npm install`
- Frontend production build: `npm run build`
- Docker configuration was updated to a functional state for local `docker compose` execution.

## Deferred improvements

- SSE-based monitoring updates were intentionally skipped in favor of scheduler-based polling every 15 seconds.

## What was not fully verified here

- The Compose, Dockerfiles, and application configuration were written to be runnable for evaluator verification on a normal Docker-enabled machine.
