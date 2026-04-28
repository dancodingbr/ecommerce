# Technical Discussions

Chronological record of architectural, security, and infrastructure decisions for the ecommerce platform.
Sorted by descending date (most recent first).

---

# Session: SERVICE-REGISTRY — Missing Bean Validation Provider
**Date:** 2026-04-28
**Context and Problem to Solve**

The `service-registry` container (Eureka Server) was logging `NoProviderFoundException: Unable to create a Configuration, because no Jakarta Bean Validation provider could be found` at startup, causing failures in production where validation is exercised. The root cause is a gap introduced by Spring Boot 4.x: the Eureka Server starter (`spring-cloud-starter-netflix-eureka-server`) declares a transitive dependency on the Jakarta Validation API but does not bundle an implementation. Prior to Spring Boot 4.x, Hibernate Validator was included transitively via the web starter; in 4.x it must be declared explicitly. Without it, `OptionalValidatorFactoryBean` silently degrades to a no-op validator, which Spring Cloud Eureka depends on at runtime.

**Summary of Decisions**

| Decision | Rationale |
|---|---|
| Add `spring-boot-starter-validation` to `service-registry-discovery/pom.xml` | Canonical Spring Boot way to bring Hibernate Validator onto the classpath; version managed by the Spring Boot BOM. No custom exclusions or overrides needed. |
| TDD with direct `Validation.buildDefaultValidatorFactory()` call in test | Calling the Jakarta Validation bootstrap API directly gives an unambiguous RED (throws `NoProviderFoundException`) without the fix and a deterministic GREEN after — more reliable than inspecting log output or checking an injected optional bean. |

---

# Session: SECURITY — DAST Integration
**Date:** 2026-04-28
**Context and Problem to Solve**

The CI pipeline had SAST coverage (CodeQL for Java and TypeScript, `npm audit` for frontend dependencies) but no dynamic security testing. SAST analyses source code and catches insecure patterns at compile time; it cannot detect runtime behaviour such as missing HTTP security headers, CORS misconfiguration, or information disclosure in error responses. Adding DAST fills that gap by exercising the live application over HTTP.

The primary constraint shaping the design was the GitHub Free plan quota (2,000 min/month). Running DAST on every pull request was ruled out because the full stack — seven Spring Boot services plus PostgreSQL, MongoDB, Redis, RabbitMQ, and Keycloak — takes 25–40 min to build and start from a cold runner. At a modest PR cadence that would exhaust the monthly budget within days. The solution is a monthly scheduled run (1st of each month, 02:00 UTC) with an on-demand `workflow_dispatch` trigger for releases or security-sensitive changes, costing ~40 min/month regardless of PR volume.

OWASP ZAP baseline scan was selected as the tool: passive-only (no active exploitation), ships as a Docker image, and finishes in ~5 min once the stack is up. The API Gateway (port 8080, GraphQL) is the sole scan target — the primary security boundary for all client traffic. The Angular frontend is excluded because it is a static SPA already covered by SAST. A dedicated `dast.yml` workflow file was created rather than adding to `ci.yml`, since the trigger semantics and lifecycle differ entirely from the regular CI jobs.

**Summary of Decisions**

- DAST via OWASP ZAP baseline scan (passive-only, non-destructive).
- Scan target: API Gateway only (`localhost:8080`). Frontend excluded (covered by SAST). GraphQL introspection scanning deferred.
- Monthly cron (`0 2 1 * *`) + `workflow_dispatch`. Not per-PR — GitHub Free plan quota is the binding constraint. Dedicated `dast.yml` workflow.
- Job hard timeout: 40 min (worst-case cold run). Step caps: build 25 min, readiness probe 300 s.
- ZAP exit 0/1 → pass (report uploaded). Exit 2/3 → job fails. Dev noise pre-suppressed in `rules.tsv`; severity escalated by editing that file.
- `.env.ci` committed to repo (dev-safe values only). Copied to `.env` at CI job start. No GitHub repository secrets required.

---

# Session: [AREA — Short Title]
**Date:** YYYY-MM-DD
**Context and Problem to Solve**

_What gap or problem triggered this discussion. What constraints shaped the solution. Why the chosen approach was preferred over alternatives._

**Summary of Decisions**

- _Decision statement — tool, pattern, or constraint adopted._
