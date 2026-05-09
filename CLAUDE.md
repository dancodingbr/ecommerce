# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

Microservices-based e-commerce MVP. Seven Spring Boot services communicate through an API Gateway, backed by multiple data stores and event-driven messaging. A single Angular SPA serves as the frontend.

## Build & Run

**Full platform (recommended for development):**
```bash
docker-compose up -d --build   # build and start all services
docker-compose down            # stop all services
```

**Individual Java service** (from within the service directory):
```bash
./mvnw clean package           # build
./mvnw clean package -DskipTests  # build, skip tests
./mvnw test                    # run all tests
./mvnw test -Dtest=ClassName   # run a single test class
./mvnw test -Dtest=ClassName#methodName  # run a single test method
```

**Frontend** (from `frontend/`):
```bash
npm start                      # dev server
npm run build                  # production build
npm test                       # run all unit tests
npm test -- --include='**/foo.spec.ts'  # run a single spec file
```

## Architecture

```
Angular Frontend (8087)
       ↓
API Gateway (8080)  ← Spring Cloud Gateway + GraphQL
       ├── Auth Service (8081)       → PostgreSQL + Keycloak (8082)
       ├── Product Service (8083)    → MongoDB
       ├── Cart Service (8084)       → Redis
       └── Order Service (8085)      → PostgreSQL → RabbitMQ → Notification Service (8086)

Service Registry / Eureka (8761)  ← all services self-register here

Observability Stack (LGTM):
  All services → Prometheus (9090)          ← metrics via /actuator/prometheus
  All services → Tempo (4318 OTLP HTTP)     ← distributed traces via Micrometer Tracing
  All services stdout → Grafana Alloy → Loki (3100)  ← structured JSON logs
  Grafana (3000)  ← unified dashboard: metrics + logs + traces
```

**Data flow by user journey:**
1. Browse: Frontend → Gateway → Product Service (MongoDB)
2. Auth: Frontend → Gateway → Auth Service → Keycloak (JWT issued)
3. Cart: Frontend → Gateway → Cart Service (Redis key-value)
4. Checkout: Gateway → Order Service (PostgreSQL) → publishes event to RabbitMQ
5. Notification: Notification Service consumes RabbitMQ event → sends email via MailHog SMTP

## Service Ports

| Service | Port |
|---|---|
| Nginx reverse proxy | 80 |
| API Gateway | 8080 |
| Auth Service | 8081 |
| Keycloak | 8082 |
| Product Service | 8083 |
| Cart Service | 8084 |
| Order Service | 8085 |
| Notification Service | 8086 |
| Frontend | 8087 |
| Service Registry (Eureka) | 8761 |
| pgAdmin | 5050 |
| Redis Insight | 5540 |
| RabbitMQ Management | 15672 |
| MailHog UI | 8025 |
| Grafana | 3000 |
| Prometheus | 9090 |
| Loki | 3100 |
| Tempo | 3200 |

## Key Technical Decisions

- **API Gateway uses GraphQL** — all client requests go through GraphQL endpoints on port 8080, not REST.
- **Each service has its own `pom.xml`** — there is no root-level Maven build; build or test each service independently from its directory.
- **Spring Boot 4.0.x + Spring Cloud 2025.1.0** — use matching dependency versions when adding new dependencies.
- **Keycloak handles all OAuth2/JWT** — services act as OAuth2 Resource Servers and validate tokens issued by Keycloak. Auth Service wraps Keycloak, it does not implement auth itself.
- **MongoDB stores products** with an initial data loader on startup.
- **Redis stores cart state** as key-value with connection pooling configured in Cart Service.
- **RabbitMQ decouples Order→Notification** — Order Service publishes an event after persisting the order; Notification Service is the only consumer.
- **MailHog** is the SMTP server for development email — check http://localhost:8025 to view sent emails.
- **Docker multi-stage builds** — Java services: Maven build → Alpine JRE; Frontend: Node 20 build → Nginx unprivileged.
- **Observability (LGTM stack)** — all services expose `/actuator/prometheus` (Micrometer), send OTLP traces to Tempo on port 4318, and emit JSON logs (logstash-logback-encoder) collected by Grafana Alloy → Loki. Grafana at http://localhost:3000 provides the unified dashboard with log↔trace correlation via `traceId`.

## Project Structure

```
ecommerce/
├── api-gateway/          # Spring Cloud Gateway + GraphQL routing
├── service-registry/     # Eureka Server
├── auth-service/         # Keycloak adapter + user management
├── product-service/      # Product catalog (MongoDB)
├── cart-service/         # Shopping cart state (Redis)
├── order-service/        # Order persistence (PostgreSQL) + RabbitMQ producer
├── notification-service/ # Email consumer (RabbitMQ) via MailHog
├── frontend/             # Angular 20 SPA + TailwindCSS
├── docker/               # Keycloak realm config, DB data volumes, Nginx config, observability configs
├── docker-compose.yml    # Full platform orchestration
└── .env                  # Keycloak, DB credentials, RabbitMQ, mail config
```

Each Java service follows standard Spring Boot layout: `src/main/java/com/ecommerce/{service}/` and `src/main/resources/application.yaml` for runtime config.

## Design Principles

Apply KISS, YAGNI, and SOLID principles alongside Clean Code practices (meaningful naming, small functions, and minimal side effects). Prioritize AHA over DRY whenever it improves long-term readability and reduces premature abstraction.

## Testing

- No task is "Done" without a 100% pass rate on all new logic.
- **E2E tests are first-class citizens:** When planning any feature that touches user-facing flows, always include automated Playwright E2E tests as part of the plan. Write the actual test code in the plan (not prose descriptions). Manual smoke testing during user validation is supplementary only — it does not replace automated E2E coverage.

## Debugging & Troubleshooting Protocol

When a runtime bug is reported (e.g., "it fails when I click X"):

1. **Collect concrete evidence first — before hypothesizing.** Identify the closest observable artifact to the failure (logs, request/response payloads, stack traces, test output) and gather it before forming any theory.
2. **Cap the investigation at 2 hypotheses.** If two hypotheses do not produce a confirmed fix, stop reasoning and request more evidence (step 1). Do not continue guessing.
3. **Prefer defensive coding at write-time.** Any assumption about the runtime environment (API availability, external state, third-party behavior) must be validated or guarded at the time of writing — not fixed reactively after a bug report.
4. **Distinguish environment differences early.** When the same code behaves differently in two environments (CI vs local, test vs browser, dev vs prod), treat the environment delta as the first investigable variable, not the code.

## Quality Gates

- **Code Coverage:** New code must have ≥ 80% line coverage. Uncovered branches are not "Done."
- **Regression Tests:** Re-run functional and non-functional tests to ensure previously passing tests still pass after any change.

## Task Completion Protocol

1. Before starting the implementation of a new task, run `git checkout master && git pull --rebase origin master` to ensure the local master is up to date, then create a new branch for these changes.
2. Implement the task using TDD (Red → Green → Refactor).
3. Run the full local test suite and confirm all tests pass:
   - **Docker check:** Before running integration or E2E tests, verify the Docker daemon is running (`docker info`). If it is not running, start Docker Desktop (or ask the user to start it manually, if needed) and wait for it to be ready before proceeding — never skip this step.
   - Backend: `./mvnw test` in each modified service directory
   - Frontend unit tests: `cd frontend && npm test -- --watch=false`
   - Run E2E tests against the built stack before proceeding:
      - Build and start the full stack: `docker compose up -d --build --wait`
      - Run: `cd frontend && npm run e2e`
   - Run a Lighthouse performance audit before asking for user validation:
      - **Prerequisite:** Full stack must already be running.
      - **Tool:** Google Chrome → DevTools (F12) → Lighthouse tab.
      - **Pages to audit:** Home (`http://localhost/`) and Products (`http://localhost/products`).
      - **Modes:** Run each page twice — once with Device set to **Desktop**, once with Device set to **Mobile**.
      - **Categories:** Select **Performance** at minimum; run all categories for a complete picture.
      - **Pass criteria:** Performance score ≥ 90 on both Desktop and Mobile for every audited page.
      - **If score < 90:** Inspect the **Opportunities** and **Diagnostics** sections, address root causes, rebuild (`docker compose up -d --build --wait`), and re-run Lighthouse before proceeding.
      - **Note:** Mobile audits simulate a mid-tier 4G device — scores will naturally be lower than Desktop scores. Both must independently reach ≥ 90.
4. Validate locally and confirm the application is working according to changes done. Wait for the user validation confirmation. Turn off the application environment with `docker compose down -v`.
5. Commit with a Conventional Commits message, and then ask if it can proceed to push and open a PR.
6. Push the branch and open a PR: `gh pr create --fill`.
7. Update `docs/DISCUSSIONS.md` with a new session entry documenting the technical decisions made during this task. Prepend the entry at the top of the sessions list (file is sorted descending by date). Use the existing session format: a `# Session:` heading with the area and short title, the date, a **Context and Problem to Solve** paragraph summarising the problem, constraints, and trade-offs, and a **Summary of Decisions** table with one row per significant decision. Only record decisions with relevant architectural weight or non-obvious trade-offs — skip decisions where the choice was obvious and constraint-free. Commit the update as `docs: update DISCUSSIONS.md` on the same branch and push.

## Git & Delivery Workflow

- **Commit Pattern:** Use Conventional Commits (e.g., `feat:`, `fix:`, `docs:`, `refactor:`, `chore:`). Use `feat:` for user story implementations, `ci:` for CI/tooling changes, `fix:`, `docs:`, `refactor:`, or `chore:` as appropriate.
- **Atomic Commits:** Commit after every "Green" phase of a TDD cycle. Do not bundle multiple features into one commit.
- **Pre-Push Check:** Before suggesting a push, verify that tests pass locally.
- **Breaking Changes:** If a change breaks an API contract, the commit must include `BREAKING CHANGE:` in the footer.
- **Documentation:** When a feature is completed, update docs within the same commit as the feature.
