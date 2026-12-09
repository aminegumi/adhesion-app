# AI-Assisted Medication Adherence Platform

> Educational prototype, not a medical device or clinically validated decision-support system. Do not use real patient data for demos.

A multi-component application for exploring medication adherence tracking, psychometric assessments, risk scoring and AI-assisted interactions.

## Architecture
| Component | Implementation |
| --- | --- |
| Backend | Java / Spring Boot, PostgreSQL |
| Web clients | Angular (adhesion-web-angular, adhesion-admin-angular) |
| Mobile | Flutter (adhesion_app_client_flutter) |
| AI service | Python, Flask, OpenCV, ONNX Runtime (ai-backend) |
| Quality | Maven tests, JaCoCo, SonarQube, JMeter, Selenium, GitHub Actions configuration |

## AI approach
- Adherence scoring combines behavioral history, assessment scores and treatment/temporal factors using fixed, manually specified weights (35%, 20%, 15%, 10%, 8%, 7%, 5%). This is a heuristic, not evidence of a trained predictive model or calibrated probability.
- The historical Python ONNX facial-expression integration is retained for code review only. Camera streaming, emotion inference, arbitrary chat and personal text analysis are retired in the current version. The authenticated Java relay supports fixed synthetic engineering scenarios, offline by default.
- An explanation service generates rule-based textual explanations from scores. Clinical validity has not been demonstrated.
- External model components are included in the repository; verify attribution and redistribution rights before release.

## Reproducible ML experiment

The separate [ml-evaluation module](ml-evaluation/README.md) compares a fixed-weight heuristic, a constant baseline, logistic regression and random forest on 3,600 synthetic observations from 600 artificial groups. Train/test groups do not overlap. On seed 42, ROC-AUC was 0.5000, 0.7349, 0.7534 and 0.7428 respectively. These are simulation results only, not medical validation; no model is deployed.

The fixed-weight implementation also passed its numerical contract tests on 1,000 seeded vectors. See [scoring evaluation](docs/adherence-score-evaluation.md), [score CI](https://github.com/aminegumi/ai-medication-adherence/actions/runs/48332093617) and [ML benchmark CI](https://github.com/aminegumi/ai-medication-adherence/actions/runs/48335293402).

## Run the verified local engineering demo

```bash
git clone https://github.com/aminegumi/ai-medication-adherence.git
cd ai-medication-adherence
git checkout develop
docker compose -f compose.backend-demo.yml up --build -d
```

Open [the local demonstration](http://127.0.0.1:8082/demo/index.html) after the backend is healthy. It creates a fictional account, verifies its own profile, displays structured synthetic responses, and signs out. No provider key or real data is required.

Stop and remove the disposable demo database with `docker compose -f compose.backend-demo.yml down --volumes` (destroys that demo's stored data).

The root Compose file is for SonarQube, not a complete application deployment. The legacy Angular and Flutter clinical flows have not been fully migrated or tested end to end.

## Standalone AI service

See [local development and architecture](docs/ai-service.md). All seven Flask routes have explicit dispositions checked by four tests; the five historical camera/AI routes return 410. [Current CI](https://github.com/aminegumi/ai-medication-adherence/actions/runs/48340854830). No direct mobile provider calls.

## Local backend demonstration

See [local backend demo](docs/local-backend-demo.md). Spring Boot and a disposable PostgreSQL instance passed container startup and regression checks in [GitHub Actions](https://github.com/aminegumi/ai-medication-adherence/actions/runs/48318609823). The standalone AI container was independently verified in [this run](https://github.com/aminegumi/ai-medication-adherence/actions/runs/48317411971).

The [security migration #119](https://github.com/aminegumi/ai-medication-adherence/pull/119) is merged on develop (code merge d6d5799). All 95 Spring API mappings have explicit access policies; seven are deliberately denied. See [route policy](docs/route-policy.md) and [authentication and demonstration](docs/authentication-migration.md). The audited revision passed 11 CI jobs, including 37 targeted Java tests, the four Flask tests, both Angular builds, targeted Flutter tests, PostgreSQL and container checks, and the Chromium demo. [Verified run and screenshots](https://github.com/aminegumi/ai-medication-adherence/actions/runs/48340854757).

Administrator bootstrap is opt-in and does not reset existing users. Do not expose this prototype publicly or use real health data.

## Quality and limitations
The complete standard Maven suite passed **567 tests, zero failures, zero errors and zero skipped** in [PR #123](https://github.com/aminegumi/ai-medication-adherence/pull/123). [CI report and JaCoCo artifact](https://github.com/aminegumi/ai-medication-adherence/actions/runs/48349368207). The separate historical Selenium profile is excluded. See [regression migration](docs/historical-test-migration.md).

See [test report guide](TEST-REPORTS-README.md) and [quality plan](PAQ.md). Coverage targets in the plan are goals, not verified achieved scores. Before release: validate setup, pin dependencies, evaluate the scoring baseline on appropriate synthetic or authorized data, document limitations, and verify privacy, security, and third-party licenses. Configure API credentials through environment variables only; never commit them.
