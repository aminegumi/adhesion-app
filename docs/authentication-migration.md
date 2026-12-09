# Authenticated local engineering demo — consolidated version

The merged develop version replaces placeholder UUIDs with expiring server-verified bearer sessions. Every mapped API route has an explicit access policy, including seven deliberately denied historical endpoints. It is not a production or clinical application.

## Run the demonstrator

From develop:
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

## Verified revision and limits

[PR #119](https://github.com/aminegumi/ai-medication-adherence/pull/119) merged into develop after 11 successful jobs on tested revision 6fb47920e6f6185d149ba81f2ca09b4a071aa993. The [CI report](https://github.com/aminegumi/ai-medication-adherence/actions/runs/48340854757) includes 37 targeted Java tests and genuine browser screenshots (artifact retention applies). The runtime inventory exactly matches all 95 controller method/path combinations. The suite rejects unauthenticated/invalid-token access to all 93 non-public endpoints, wrong roles/missing ownership on the relevant routes, foreign ownership in all six creation payloads, and retired operations even for admins. See [route policy](route-policy.md).

Session submission, educational overall scoring, profile creation and manual tracking are available with reviewed ownership checks. Legacy personalized AI and camera endpoints are retired rather than reopened. Existing Angular admin paths and other clinical client flows are not fully migrated. The standard Maven suite has since been migrated and passed 567 tests without failures, errors or skips ([PR #123](https://github.com/aminegumi/ai-medication-adherence/pull/123)). The separate historical Selenium scenarios remain unverified. Full frontend integration, login rate limiting, production TLS/session storage, credential rotation and privacy/licensing review remain outstanding. Use only a disposable local demo with synthetic data.
