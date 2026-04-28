# Technical Discussions

Chronological record of architectural, security, and infrastructure decisions for the ecommerce platform.
Sorted by descending date (most recent first).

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
