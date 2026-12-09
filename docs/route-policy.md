# API access policy — local synthetic demo

All 95 mapped Spring controller method/path combinations have an explicit policy. Unlisted routes fail closed. Public: registration/login. AUTH: signed-in user. ADMIN: current admin role (separate consent check for user records). OWNER: authenticated account ID. BODY_OWNER: controller validates the body owner. RESOURCE: persisted ownership, including nested resources. RETIRED: explicitly denied, not accidentally omitted.

Legacy personalized LLM endpoints, facial analysis, and global psychological profile listing are deliberately disabled. The synthetic LLM relay is the only permitted external provider path. Treatment records are manual tracking records; no automatic prescription or dosing instructions are generated. Existing historic data is not deleted.

| Method | Path | Policy | Ownership |
|---|---|---|---|
| DELETE | `/api/treatment-plans/medications/{medicationId}` | RESOURCE | planMedication |
| DELETE | `/api/medications/{medicationId}` | RESOURCE | userMedication |
| DELETE | `/api/predictions/user/{userId}` | OWNER | userId |
| DELETE | `/api/treatment-plans/{id}` | RESOURCE | plan |
| DELETE | `/api/predictions/{id}` | RESOURCE | prediction |
| DELETE | `/api/questions/{id}` | ADMIN | — |
| DELETE | `/api/tests/{id}` | ADMIN | — |
| GET | `/api/admin/users/consented` | ADMIN | — |
| GET | `/api/admin/admins` | ADMIN | — |
| GET | `/api/admin/users` | ADMIN | — |
| GET | `/api/profiles` | RETIRED | — |
| GET | `/api/users` | ADMIN | — |
| GET | `/api/tests` | AUTH | — |
| GET | `/api/treatment-plans/medications/user/{userId}/notifications` | OWNER | userId |
| GET | `/api/treatment-plans/medications/user/{userId}/chronic` | OWNER | userId |
| GET | `/api/treatment-plans/medications/user/{userId}/active` | OWNER | userId |
| GET | `/api/treatment-plans/tasks/user/{userId}/pending` | OWNER | userId |
| GET | `/api/treatment-plans/tasks/user/{userId}/today` | OWNER | userId |
| GET | `/api/treatment-plans/medications/user/{userId}` | OWNER | userId |
| GET | `/api/admin/users/{userId}/treatment-plans` | ADMIN | — |
| GET | `/api/recommendations/user/{userId}/active` | OWNER | userId |
| GET | `/api/treatment-plans/user/{userId}/active` | OWNER | userId |
| GET | `/api/treatment-plans/{planId}/medications` | RESOURCE | plan |
| GET | `/api/admin/users/{userId}/test-results` | ADMIN | — |
| GET | `/api/sessions/patient/{userId}/history` | OWNER | userId |
| GET | `/api/medications/user/{userId}/active` | OWNER | userId |
| GET | `/api/predictions/adherence/{userId}` | OWNER | userId |
| GET | `/api/profiles/user/{userId}/latest` | OWNER | userId |
| GET | `/api/recommendations/user/{userId}` | OWNER | userId |
| GET | `/api/treatment-plans/user/{userId}` | OWNER | userId |
| GET | `/api/medications/{medicationId}` | RESOURCE | userMedication |
| GET | `/api/predictions/user/{userId}` | OWNER | userId |
| GET | `/api/medications/user/{userId}` | OWNER | userId |
| GET | `/api/doses/user/{userId}/today` | OWNER | userId |
| GET | `/api/doses/user/{userId}/range` | OWNER | userId |
| GET | `/api/doses/user/{userId}/stats` | OWNER | userId |
| GET | `/api/questions/test/{testId}` | AUTH | — |
| GET | `/api/adherence/user/{userId}` | OWNER | userId |
| GET | `/api/profiles/user/{userId}` | OWNER | userId |
| GET | `/api/consents/user/{userId}` | OWNER | userId |
| GET | `/api/sessions/{id}/result` | RESOURCE | session |
| GET | `/api/treatment-plans/{id}` | RESOURCE | plan |
| GET | `/api/plans/user/{userId}` | OWNER | userId |
| GET | `/api/tests/code/{code}` | AUTH | — |
| GET | `/api/users/{id}/status` | OWNER | id |
| GET | `/api/questions/{id}` | AUTH | — |
| GET | `/api/profiles/{id}` | RESOURCE | profile |
| GET | `/api/tests/{id}` | AUTH | — |
| GET | `/api/users/{id}` | OWNER | id |
| GET | `/api/doses/user/{userId}/date/{date}` | OWNER | userId |
| PATCH | `/api/medications/{medicationId}/toggle-reminders` | RESOURCE | userMedication |
| PATCH | `/api/medications/{medicationId}/toggle-active` | RESOURCE | userMedication |
| POST | `/api/ai/analyze-facial-emotion` | RETIRED | — |
| POST | `/api/ai/recommendations` | RETIRED | — |
| POST | `/api/ai/detect-emotions` | RETIRED | — |
| POST | `/api/ai/treatment-plan` | RETIRED | — |
| POST | `/api/treatment-plans` | BODY_OWNER | — |
| POST | `/api/ai/analyze-test` | RETIRED | — |
| POST | `/api/sessions/start` | BODY_OWNER | — |
| POST | `/api/auth/register` | PUBLIC | — |
| POST | `/api/ai/motivation` | RETIRED | — |
| POST | `/api/admin/create` | ADMIN | — |
| POST | `/api/auth/logout` | AUTH | — |
| POST | `/api/predictions` | BODY_OWNER | — |
| POST | `/api/medications` | BODY_OWNER | — |
| POST | `/api/auth/login` | PUBLIC | — |
| POST | `/api/questions` | ADMIN | — |
| POST | `/api/profiles` | BODY_OWNER | — |
| POST | `/api/tests` | ADMIN | — |
| POST | `/api/plans` | BODY_OWNER | — |
| POST | `/api/medications/user/{userId}/generate-schedule` | OWNER | userId |
| POST | `/api/treatment-plans/{planId}/sync-medications` | RESOURCE | plan |
| POST | `/api/treatment-plans/tasks/{taskId}/complete` | RESOURCE | task |
| POST | `/api/treatment-plans/{planId}/medications` | RESOURCE | plan |
| POST | `/api/recommendations/generate/{userId}` | OWNER | userId |
| POST | `/api/consents/user/{userId}/revoke` | OWNER | userId |
| POST | `/api/recommendations/{id}/complete` | RESOURCE | recommendation |
| POST | `/api/consents/user/{userId}/grant` | OWNER | userId |
| POST | `/api/recommendations/{id}/dismiss` | RESOURCE | recommendation |
| POST | `/api/adherence/user/{userId}` | OWNER | userId |
| POST | `/api/users/{id}/deactivate` | ADMIN | — |
| POST | `/api/doses/{doseId}/action` | RESOURCE | dose |
| POST | `/api/sessions/{id}/submit` | RESOURCE | session |
| POST | `/api/users/{id}/activate` | ADMIN | — |
| POST | `/api/doses/{doseId}/take` | RESOURCE | dose |
| POST | `/api/ai/demo/{scenario}` | AUTH | — |
| POST | `/api/scores/{sessionId}/compute/{dimension}` | RESOURCE | session |
| PUT | `/api/treatment-plans/medications/{medicationId}` | RESOURCE | planMedication |
| PUT | `/api/medications/{medicationId}/times` | RESOURCE | userMedication |
| PUT | `/api/medications/{medicationId}` | RESOURCE | userMedication |
| PUT | `/api/treatment-plans/{id}` | RESOURCE | plan |
| PUT | `/api/users/{id}/consent` | OWNER | id |
| PUT | `/api/questions/{id}` | ADMIN | — |
| PUT | `/api/tests/{id}` | ADMIN | — |
| PUT | `/api/users/{id}` | OWNER | id |

Separate public local demo assets and health endpoints are allowlisted. No production or clinical validation. Runtime route inventory and authorization regression tests do not establish exhaustive business correctness.

## Flask route policy

| Method | Route | Disposition |
|---|---|---|
| GET | / | Local service status |
| GET | /health | Local health; does not initialize camera |
| GET | /video | Retired (410) |
| GET | /emotion | Retired (410) |
| POST | /chat | Retired (410) |
| POST | /motivation | Retired (410) |
| POST | /analyze-text | Retired (410) |

No unauthenticated arbitrary provider path, camera stream or emotion history remains active. All seven routes are checked in the Flask suite.

## Verification record

Tested commit: `6fb47920e6f6185d149ba81f2ca09b4a071aa993`. [Java integration report](https://github.com/aminegumi/ai-medication-adherence/actions/runs/48340854757) and [Flask route report](https://github.com/aminegumi/ai-medication-adherence/actions/runs/48340854830). PR #119 was merged into develop after all 11 jobs passed. This is route inventory and authorization coverage plus selected functional and browser tests, not exhaustive positive-path business testing.
