# Technical Discussions

Chronological record of architectural, security, and infrastructure decisions for the ecommerce platform.
Sorted by descending date (most recent first).

---

# Session: PERF — Fix CLS 0.997 from Angular Bootstrap Delay
**Date:** 2026-05-07
**Context and Problem to Solve**

After deploying the previous round of performance fixes, production Lighthouse reported Performance 76/100 with CLS 0.997 — worse than before. Root cause: a 3-level sequential JS chain (index.html → main.js → home.chunk → productList.chunk = 299ms total) left `<app-root>` blank for ~300ms before Angular rendered all content at once. The entire viewport shift from blank→content was recorded as CLS. The earlier skeleton fix addressed the wrong level of CLS (in-session product grid layout), not the Angular bootstrap CLS.

**Summary of Decisions**

| Decision | Rationale |
|---|---|
| **Make Home and ProductList routes non-lazy** | Home already statically imported ProductList; both were in separate lazy chunks due to `loadComponent`. Moving both to `component:` (static) collapsed the 3-level JS chain to 1. Initial bundle grows from ~12 KB to ~19 KB (gzipped) — still tiny, well under 1 MB error budget. |
| **Inline CSS skeleton in `index.html` inside `<app-root>`** | Angular replaces `<app-root>` children on bootstrap, so any HTML placed there is visible during the JS loading gap and removed automatically. A pure-CSS skeleton (no Tailwind — CSS bundle not yet loaded) mirrors the home page layout (header, dark hero, 4-col product grid). The shift becomes skeleton→content instead of blank→content, reducing CLS to near zero. |
| **Keep all other routes lazy** | Only Home and ProductList are on the initial page. All other routes (product-details, cart, checkout, dashboard, login, register) remain lazy and are preloaded in the background via `PreloadAllModules`. |

---

# Session: PERF — Lighthouse Score Improvements (CLS, Accessibility, SEO)
**Date:** 2026-05-07
**Context and Problem to Solve**

A production Lighthouse audit against `https://ecommerce.devoyager.cloud/` returned Performance 78/100, Accessibility 79/100, SEO 83/100, Best Practices 100/100. The Performance failure was driven entirely by CLS 0.602 — every other metric (FCP 0.4 s, LCP 0.5 s, TBT 0 ms) was already excellent. The CLS originated from the product list skeleton being structurally different from the loaded product grid (different column count, `h-80` fixed heights vs. `aspect-square` cards), causing a large height change when the async data resolved. Accessibility failures were icon-button labelling and insufficient contrast ratios. SEO failures were a missing meta description and `robots.txt` returning the SPA's `index.html` fallback.

**Summary of Decisions**

| Decision | Rationale |
|---|---|
| **Replace flat skeleton with card-shaped skeleton** | The original skeleton used `h-80` divs in a mismatched 4-column grid. When 8+ products loaded into a 4-col/3-col/2-col responsive grid with `aspect-square` image containers, the height jump caused CLS 0.602. The new skeleton uses the identical grid classes and card structure (aspect-square image placeholder, text stubs, button stub) so the height change on load is negligible. |
| **`<picture>` + WebP with PNG fallback** | Product images were served as PNG (up to 433 KB). Converting to WebP and wrapping in `<picture>` reduced transfer sizes by 92–95% (433 KB → 31 KB for the largest) without changing the `imageUrl` field in MongoDB. The `webpUrl()` helper in each component derives the `.webp` path from the `.png` URL; browsers without WebP support fall back to the PNG `<img src>`. |
| **`width`/`height` on `<img>` tags** | Explicit intrinsic dimensions allow the browser to reserve space before the image response arrives, preventing any residual CLS from image-specific load timing. |
| **`h1` → `h2` in product-list** | The product-list component is embedded inside `home.html` which already has an `h1`. A second `h1` broke heading hierarchy on the home page. Changing to `h2` fixes the hierarchy on both the home page and the standalone `/products` route. |
| **`h3` → `h2` for "Description" in product-details** | The product name was `h1`; "Description" was `h3` with no intervening `h2`, triggering Lighthouse's heading-skip audit. |
| **`text-slate-400` → `text-slate-600` for footer and description label** | `text-slate-400` on white background has contrast ratio 2.63, below the WCAG AA minimum of 4.5:1. `text-slate-600` achieves ~5.9:1. |
| **`robots.txt` in `public/`** | Nginx was serving `index.html` for `/robots.txt` requests because no such file existed and the SPA fallback catches all unknown paths. A real `robots.txt` in `public/` is copied to the build output root and served directly. |

---

# Session: PERF — Cold Start Fix and Lighthouse Protocol
**Date:** 2026-05-07
**Context and Problem to Solve**

On first browser session (no cache), navigating between pages triggered separate network round-trips for each lazy route's JS chunk. The root cause was twofold: docker-compose was building the Angular SPA in development mode (no minification, no tree-shaking, ~2.3 MB initial chunks), and the router had no preloading strategy so lazy chunks were fetched on demand. The goal was to fix the cold-start lag and formalise a Lighthouse performance gate (≥90 on Desktop and Mobile) in the Task Completion Protocol.

Service Worker / PWA was considered but deferred: it requires HTTPS for production VPS use and adds operational complexity. The two simpler changes — production build and preloading — addressed the in-session cold start without any new runtime dependency.

**Summary of Decisions**

| Decision | Rationale |
|---|---|
| **Switch `docker-compose.yml` `BUILD_CONFIG` from `development` to `production`** | The dev build disables all Angular optimisation (no tree-shaking, no minification, source maps embedded). The main bundle dropped from ~2.3 MB to ~12 kB — the single highest-impact change. The Angular CLI already defaults to `production`; docker-compose was overriding it unnecessarily. |
| **`withPreloading(PreloadAllModules)` in the router** | All routes use `loadComponent()` lazy loading but with no preloading strategy, every in-session navigation was a cold fetch. `PreloadAllModules` background-fetches all lazy chunks immediately after the initial page loads, making subsequent navigations instant within a session. |
| **Deferred PWA/Service Worker** | A service worker would eliminate the between-session cold start (browser cache cleared), but requires HTTPS on the VPS and `@angular/service-worker` as a new runtime dependency. Deferred until SSL is in place on the production environment. |
| **Lighthouse ≥90 gate in Task Completion Protocol** | Added as step 5 (between E2E and local validation) to make performance a first-class quality gate alongside correctness. Both Desktop and Mobile must independently reach ≥90, run against the locally running production stack at `http://localhost/`. |

---

# Session: AUTH — Friendly Login Error Feedback
**Date:** 2026-05-06
**Context and Problem to Solve**

The login endpoint returned a generic 500 "An unexpected error occurred" for all Keycloak authentication failures (wrong credentials, locked accounts). Users had no way to know whether they typed the wrong password or had their account locked after too many attempts. The fix required two layers: the auth-service needed to translate Keycloak errors into meaningful HTTP responses, and the frontend needed to display those messages instead of a hardcoded string.

The key challenge: Keycloak 26 intentionally returns `"Invalid user credentials"` for both wrong passwords AND temporarily-locked accounts (to prevent account enumeration). Detecting the locked state requires a secondary call to the Keycloak admin attack-detection API using the service account's `client_credentials` token.

**Summary of Decisions**

| Decision | Rationale |
|---|---|
| **`onStatus(4xx)` in `generateToken()` with admin API lockout check** | Keycloak's token endpoint returns the same `error_description` for wrong credentials and locked accounts. The only reliable way to distinguish them is to query `/admin/realms/{realm}/attack-detection/brute-force/users/{userId}` and check `disabled: true`. The service account (`external-client`) already has `serviceAccountsEnabled: true`. |
| **`switchIfEmpty(Mono.just(false))` on the admin user-lookup Flux** | When the user doesn't exist in Keycloak, the user-lookup returns an empty list → `.next()` emits nothing → the lockout check returns `Mono.empty()`. Without `switchIfEmpty`, the `onStatus` handler returns an empty Mono, WebClient bypasses error handling, and `bodyToMono(LoginResponse.class)` fails on the raw 401 body → 500. |
| **`onErrorReturn(false)` as outer fallback** | If the admin API is unreachable (network error, Keycloak unavailable), the lockout check degrades to "not locked" → user gets "Invalid username or password." rather than a 500. |
| **`err.error.detail` in `login.ts` error handler** | The frontend previously hardcoded `'Invalid Credentials. Please try again.'` regardless of server response. Reads `err.error.detail` from the ProblemDetail response body, falling back to a generic message only when the detail is absent. |

---

# Session: SECURITY — Application Security Improvements
**Date:** 2026-05-05
**Context and Problem to Solve**

A systematic security review of the platform (static code analysis + threat modelling) identified several vulnerabilities across the microservices stack. The most critical was an IDOR (Insecure Direct Object Reference) in the Cart Service: the service had no Spring Security dependency, allowing any authenticated user to read or modify any other user's cart by changing the `{userId}` path parameter. Additionally, all four GraphQL cart mutations accepted `userId` as a client-supplied input rather than extracting it from the JWT, meaning an unauthenticated attacker could invoke cart mutations without any token. Beyond the IDOR, other findings included missing HTTP security headers, overly permissive CORS configuration, disabled Keycloak brute-force protection, publicly accessible actuator endpoints, debug-level OAuth2 logging, and no automated secret or container image scanning in CI.

All fixes were validated end-to-end: 96/96 unit tests pass and 39/39 Playwright E2E tests pass against the full Docker stack.

**Summary of Decisions**

| Decision | Rationale |
|---|---|
| **Cart ownership validation via `ReactiveSecurityContextHolder` in CartController** | `@AuthenticationPrincipal Jwt jwt` resolves to null in `@WebFluxTest` slices when the auto-configured security doesn't use JWT resource server. `ReactiveSecurityContextHolder.getContext()` is testable with `@WithMockUser` and avoids the argument resolver entirely. |
| **JWT extracted in `CartClient` (api-gateway), not in `CartGraphQLController`** | Mirrors the existing `OrderClient` pattern. `@GraphQlTest` mocks `CartClient` entirely, so the JWT extraction is transparent to controller tests. Centralising it in the client also ensures JWT is forwarded to cart-service for REST routes. |
| **`/graphql/**` kept in `permitAll()`; ownership enforced at cart-service** | Removing `/graphql/**` from permitAll broke unauthenticated product browsing (products query requires no auth). Security is correctly enforced in two layers: CartController validates JWT ownership; CartClient requires JWT for all cart-service calls. An unauthenticated cart mutation silently returns null without modifying any state. |
| **`FeignJwtInterceptor` in order-service** | After cart-service gained JWT auth, the order-service's Feign calls to cart-service (to fetch cart items before placing an order, and to clear the cart after) started returning 401. A `RequestInterceptor` forwarding the user's JWT from `SecurityContextHolder` was the minimal fix that doesn't change Feign client signatures. |
| **api-gateway order-service timelimiter raised to 30s** | The first checkout after a cold start involves cart-service fetching Keycloak's JWK set and order-service establishing its first RabbitMQ connection. This burst of first-request latency was exceeding the original 10s limit. 30s is sufficient for cold start; warm requests take <2s. |
| **nginx CSP `connect-src` uses `http://localhost:8080`** | The Angular SPA is built with `API_URL=http://localhost:8080`. Using the Docker-internal hostname (`http://api-gateway:8080`) in the nginx CSP blocked the browser from reaching the API, breaking all product and cart E2E tests. |
| **Keycloak `bruteForceProtected: true`, `failureFactor: 5`** | The realm previously had `bruteForceProtected: false`, making brute-force attacks viable even through the api-gateway rate limiter (which only applies to the gateway port, not the directly-exposed Keycloak port 8082). The gateway auth rate limiter burst was reduced from 10 to 5 to align with the Keycloak lockout threshold. |
| **`show-details: when-authorized` on all actuator health endpoints** | `always` was exposing DB connection URLs, Redis host/port, and circuit breaker states to the internet without authentication. |

---

# Session: FRONTEND — Centralise API URL in Root .env
**Date:** 2026-05-02
**Context and Problem to Solve**

The Angular frontend had the API Gateway URL hardcoded in two separate TypeScript files (`environment.ts` → `https://ecommerce-dancodingbr.duckdns.org`, `environment.development.ts` → `http://localhost:8080`). Changing the URL required editing source files, and the value was invisible to the rest of the platform configuration which lives entirely in the root `.env` file. The goal was a single `.env` entry (`API_URL`) that all environments — local dev, Docker Compose, and CI — read at build time, with no changes to any consumers of `environment.apiUrl`.

The key constraint is that Angular compiles to a static SPA: the URL must be baked in at build time, not injected at runtime. This ruled out nginx `envsubst` approaches and required a build-time injection strategy that works identically for `npm start`, `ng test`, and Docker multi-stage builds.

**Summary of Decisions**

| Decision | Rationale |
|---|---|
| **`@ngx-env/builder@20.1.1`** wrapping `@angular/build:application` | Provides build-time `import.meta.env.*` injection that esbuild understands. Only package with native support for Angular's esbuild builder without requiring webpack or a custom plugin. Version pinned to 20.x to match `@angular/build@20.3.x`. |
| **`prefix: "API_"` and `files: ["../.env"]` in `angular.json` `ngxEnv` options** | `prefix` limits exposure to only `API_*` variables (security — avoids leaking secrets from root `.env`). `files: ["../.env"]` loads the root env file directly for local `npm start` and `ng test`, removing the need for `dotenv-cli` wrappers in scripts. |
| **Keep `environment.ts` / `environment.development.ts` as the abstraction layer** | Consumers (`app.config.ts`, `auth.ts`, `auth.spec.ts`) continue using `environment.apiUrl` unchanged. The refactor is entirely inside the environment files — minimal diff, zero consumer changes. |
| **Dot notation `import.meta.env.API_URL`** instead of bracket notation | esbuild's `define` substitution only replaces statically-resolvable dot-notation paths. Bracket notation (`import.meta.env['API_URL']`) is not replaced, leaving `import.meta.env` as `undefined` at runtime and throwing a `TypeError`. |
| **`ngxEnv` config duplicated in both `build` and `test` targets in `angular.json`** | The karma builder does not inherit options from the `build` target. Without `ngxEnv` in `test.options`, `import.meta.env` remains undefined in the Karma test bundle, breaking all specs that import environment files. |
| **`ARG API_URL` + `ENV API_URL=${API_URL}` in `frontend/Dockerfile`** | Docker `ARG` values are not visible to `process.env` inside `RUN` commands. Promoting to `ENV` is required so `@ngx-env/builder` can read it during the Angular build step. |
| **`package-lock.json` regenerated with `node:20-alpine` npm** | The lock file was initially generated by npm 11 (local Node 25), which produced a format that npm 10 (Node 20 Docker builder) rejected with `EUSAGE`. Regenerating inside the target container produces a lock file that passes `npm ci` in Docker without deviating from the production runtime. |

---

# Session: QUALITY — Unified SonarQube Dashboard
**Date:** 2026-04-29
**Context and Problem to Solve**

The project had solid per-signal quality tooling (JaCoCo XML coverage, Surefire XML test reports, Karma/LCOV for the Angular frontend, CodeQL SAST, and OWASP ZAP DAST) but all signals were completely siloed — no cross-service aggregation, no historical trends, and no single place to evaluate the system's overall quality posture. The goal was a single unified UI that answers "is the system healthy across all dimensions?" without having to open four different tools.

The key constraint was that the local developer machine does not have sufficient RAM (~2 GB required) to run SonarQube. The production server does. This ruled out embedding SonarQube in the default `docker compose up` flow and required a solution where the dashboard is hosted remotely while local dev is unaffected.

**Summary of Decisions**

| Decision | Rationale |
|---|---|
| **SonarQube Community Edition** as the unified quality portal | Only tool that covers all dimensions in one dashboard: coverage (JaCoCo XML), test results (Surefire XML), SAST (own analyser), code smells, duplication, and security hotspots. Free, self-hosted, industry standard. |
| **Docker Compose `quality` profile** for SonarQube containers | Prevents SonarQube from starting on local dev machines (`docker compose up -d` is unaffected). Deploy on the production server with `docker compose --profile quality up -d`. Keeps dev experience identical to before. |
| **Dedicated `sonarqube-db` (PostgreSQL)** instead of reusing an existing DB | SonarQube's internal schema is large and upgrade-sensitive. Sharing with Keycloak or Order DB would couple their lifecycles unnecessarily. |
| **Sonar properties in each `pom.xml`** (`sonar.coverage.jacoco.xmlReportPaths`, `sonar.junit.reportPaths`) | Keeps configuration co-located with the service, version-controlled, and immediately usable without CLI flags. Existing JaCoCo XML and Surefire XML are already generated by `mvn test` — no extra steps. |
| **JaCoCo plugin added to `service-registry-discovery/pom.xml`** | Was the only service without it. Adding it here makes coverage consistent across all 7 services and enables SonarQube to show accurate coverage data rather than 0%. |
| **LCOV reporter via `karma.conf.js`** instead of relying on HTML-only output | SonarQube requires `lcov.info` format for JavaScript/TypeScript coverage. Karma's default Angular build had no explicit `karma.conf.js`; creating one adds the LCOV reporter without removing the existing HTML output. |
| **`scripts/zap-to-sonar.py`** to bridge DAST findings into SonarQube | ZAP JSON and SonarQube Generic Issue Format are incompatible. A small conversion script maps ZAP alert risk levels to SonarQube severities and pins findings to the api-gateway source tree, allowing DAST issues to appear inside the SonarQube project under "External Issues." |
| **Separate `sonar-analysis-backend` and `sonar-analysis-frontend` CI jobs** | Avoids re-running tests (expensive). Each job downloads the JaCoCo/Surefire/LCOV artifacts already produced by the test jobs, compiles source only (`-DskipTests`), then runs `mvn sonar:sonar` / `sonar-scanner`. Gated by `needs: [build-and-test-*]` so analysis only runs after all tests pass. |
| **SonarCloud rejected in favour of self-hosted CE** | Repository is private. SonarCloud free tier covers only public repos; the paid tier is unnecessary overhead when a production server with sufficient RAM is already available. |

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
