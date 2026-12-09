# Authenticated local engineering demo — staged migration

This draft branch replaces placeholder UUIDs with expiring server-verified bearer sessions. It deliberately refuses access to unreviewed endpoints rather than opening them. It is not a production or clinical application.

## Run the demonstrator

From this branch:
```bash
docker compose -f compose.backend-demo.yml up --build -d
```
Open http://127.0.0.1:8082/demo/index.html. The page creates a fictional account, verifies its own profile, invokes two predefined engineering scenarios and revokes its session on sign-out. No credentials or real data are required. Shut down the disposable database with:
```bash
docker compose -f compose.backend-demo.yml down --volumes
```

## Security implementation

- 256-bit random opaque bearer tokens; only SHA-256 digests retained in a bounded in-memory store, 30-minute lifetime.
- Active account and role checked on every bearer request, logout revokes the token.
- Explicit HTTP allowlist; account ownership on user-id paths; database relationships for resource ids (including nested plan medication and task).
- Body ownership guards for selected creation requests and medication synchronization.
- Angular bearer interceptors limited to application API, sessionStorage rather than persistent localStorage; Flutter tokens in memory with origin checks and redirect refusal. These are demo measures, not a substitute for secure production browser/mobile session storage.

## LLM relay

POST /api/ai/demo/EXPLAIN_SCORE and /api/ai/demo/COMPARE_MODELS require an authenticated account. Default: deterministic OFFLINE_DEMO. Optional provider integration requires APP_SYNTHETIC_LLM_ENABLED=true and OPENROUTER_API_KEY configured privately on the server. Only fixed engineering prompts are forwarded; no user input, identities or health data. Bounded timeout, output schema, concurrency and request budget; explicit OFFLINE_FALLBACK and RATE_LIMITED labels. Provider tests use a mock, not a live API.

## Validation and release blockers

The CI checks token lifecycle, HTTP access, actual PostgreSQL ownership relationships, synthetic provider response parsing, client builds, Flutter session behavior and a browser demonstration. Check the latest PR run for results. Existing Angular admin routes and clinical/psychometric flows are not fully migrated. Session submissions, scores, new profile creation and unreviewed AI-assisted care generation remain blocked. The legacy branch must not be publicly deployed. Full frontend end-to-end migration, rate limiting for login/registration, production TLS/token storage, password-change revocation, privacy/licensing review and credential rotation are outstanding. Do not merge this PR just because the focused demo passes.
