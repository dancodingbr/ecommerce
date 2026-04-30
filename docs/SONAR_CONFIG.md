# Quality Dashboard — SonarQube Configuration

The project uses **SonarQube Community Edition** as a unified quality dashboard, aggregating coverage, test results, SAST findings, code smells, and duplication across all services and the frontend in a single view.

> SonarQube is **not** part of the default `docker compose up` stack — it requires ~2 GB RAM and runs only on the production server under an opt-in Docker Compose profile.

## Accessing the dashboard

Currently, SonarQube runs on the production server. Ask the project maintainer for the URL, or if you have server access:

```
http://<production-server-ip>:9000
```

The dashboard contains **7 projects**, one per service plus the frontend:

| SonarQube Project | Source |
|---|---|
| `ecommerce:api-gateway` | API Gateway (Spring Boot) |
| `ecommerce:auth-service` | Auth Service (Spring Boot) |
| `ecommerce:product-service` | Product Service (Spring Boot) |
| `ecommerce:cart-service` | Cart Service (Spring Boot) |
| `ecommerce:order-service` | Order Service (Spring Boot) |
| `ecommerce:notification-service` | Notification Service (Spring Boot) |
| `ecommerce:frontend` | Angular SPA |

Each project shows: **coverage %**, **test pass/fail counts**, **bugs**, **vulnerabilities**, **security hotspots**, **code smells**, and **duplication** — updated automatically on every push to `main` via the `SonarQube` CI jobs.

## Starting SonarQube on the production server

SonarQube is gated behind the `quality` Docker Compose profile so it not starts on developer machines:

```bash
# Start (production server only)
docker compose --profile quality up -d

# Stop
docker compose --profile quality down
```

## First-time setup

1. Open `http://<server-ip>:9000` and log in with `admin` / `admin`
2. Change the password when prompted
3. Go to **Administration → Security → Global Analysis Tokens** → create a token named `github-actions-ci`
4. Add two secrets to the GitHub repository (**Settings → Secrets and variables → Actions**):
   - `SONAR_HOST_URL` = `http://localhost:9000`
   - `SONAR_TOKEN` = the token from step 3

## Self-hosted CI runner

The SonarQube CI jobs (`SonarQube (*)` in GitHub Actions) run on a **self-hosted runner** installed on the production server (labeled `sonarqube`). This lets the runner reach SonarQube at `localhost:9000` without exposing the dashboard to the internet.

See the [runner setup guide](https://docs.github.com/en/actions/hosting-your-own-runners/managing-self-hosted-runners/adding-self-hosted-runners) and ensure the following are installed on the runner machine:

- Java 21 (Temurin)
- `sonar-scanner` CLI at `/usr/local/bin/sonar-scanner`
