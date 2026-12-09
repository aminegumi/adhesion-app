# Authentication migration — staged prototype

The previous login returned an unverified UUID and the request security policy allowed all routes. This branch adds opaque random bearer sessions with SHA-256 digests stored in memory, a 30-minute lifetime, explicit logout, active-account and current-role checks, and a deny-by-default HTTP policy.

## Scope of this first stage

Public: registration, login and local health endpoint.
Authenticated: logout, own profile and status, own consent update, read-only test/question catalog.
Admin: administration endpoints, user list and account activation/deactivation, test/question catalog mutations.
All other endpoints are intentionally blocked pending authorization review, including external AI requests and resource-ID routes.

## Required before merging

- Implement resource ownership checks using authoritative database relationships for sessions, scores, profiles, medication, doses, treatment plans, tasks, recommendations, predictions and consent records; check ownership on create/update payloads too.
- Review admin access and consent policy, including user lists and health records.
- Update Flutter to send the bearer token for all protected requests and remove login-response logging. Scope Angular interceptors to the application API, handle logout and token expiry, and test clients end to end.
- Design an authenticated LLM relay with synthetic-only fixtures, request limits, data minimization, safe handling of provider failures and no embedded provider keys.
- Add rate limiting, secure token storage, TLS, revocation on password changes and a production session store if multi-instance deployment is needed.

This is a local educational security foundation, not a production-ready auth implementation. Tokens are lost on restart. The staged policy deliberately breaks unreviewed features rather than allowing unrestricted access. Do not merge until the migration is complete.
