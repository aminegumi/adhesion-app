# Local backend demo — educational use only

**Do not deploy publicly or use real health data.** The current authentication endpoint returns a placeholder UUID; Spring Security permits requests without a verified user session. Access control and authorization need a dedicated redesign.

## Run locally

```bash
docker compose -f compose.backend-demo.yml up --build -d
curl http://127.0.0.1:8082/actuator/health
docker compose -f compose.backend-demo.yml down --volumes
```

This starts Spring Boot and a disposable PostgreSQL instance; the database has no host port. Only the backend's loopback port is published. The example database password is for the isolated disposable demo, not a deployment credential. The AI service can be run separately using compose.ai-demo.yml.

## Security regression changes

- The application binds to loopback by default outside containers.
- Admin bootstrap is disabled unless app.bootstrap-admin.email and app.bootstrap-admin.password are configured (e.g. environment variables APP_BOOTSTRAP_ADMIN_EMAIL and APP_BOOTSTRAP_ADMIN_PASSWORD). It creates only a new account and never resets or promotes existing users.
- Password hashes are excluded from JSON serialization.
- Verbose request/database and error details are disabled by default.

Existing demo databases may contain an old administrator account: rotate or remove it manually before reuse. Some legacy E2E fixtures may require adjustment for the explicit bootstrap.

## What remains

Complete authentication and per-resource authorization, authenticated server-side LLM proxy, access-control tests, privacy and licensing review, full frontend/backend integration, and dependency/security scanning. A successful health check does not establish production readiness.
