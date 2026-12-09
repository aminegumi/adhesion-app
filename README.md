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
- The Python service integrates an existing ONNX emotion classifier via OpenCV preprocessing and offers API endpoints for chat and related interactions. This demonstrates model integration, not original model training or clinical emotion assessment.
- An explanation service generates rule-based textual explanations from scores. Clinical validity has not been demonstrated.
- External model components are included in the repository; verify attribution and redistribution rights before release.

## Reproducible ML experiment

The separate [ml-evaluation module](ml-evaluation/README.md) compares a fixed-weight heuristic, a constant baseline, logistic regression and random forest on 3,600 synthetic observations from 600 artificial groups. Train/test groups do not overlap. On seed 42, ROC-AUC was 0.5000, 0.7349, 0.7534 and 0.7428 respectively. These are simulation results only, not medical validation; no model is deployed.

The fixed-weight implementation also passed its numerical contract tests on 1,000 seeded vectors. See [scoring evaluation](docs/adherence-score-evaluation.md), [score CI](https://github.com/aminegumi/ai-medication-adherence/actions/runs/48332093617) and [ML benchmark CI](https://github.com/aminegumi/ai-medication-adherence/actions/runs/48335293402).

## Development and reproduction
Review pom.xml, ai-backend/requirements.txt, frontend package manifests, and TEST-REPORTS-README.md. The current Compose configuration starts SonarQube; database and application services are commented out. A full clean-environment installation is not yet verified.

## Standalone AI service

See [local development and architecture](docs/ai-service.md). The Python 3.12 smoke-test workflow passed four offline tests in [GitHub Actions](https://github.com/aminegumi/ai-medication-adherence/actions/runs/48316584580). Server credentials must come from the environment; direct mobile provider calls are disabled pending a secure backend proxy. Full-stack deployment and actual model accuracy remain unverified.

## Local backend demonstration

See [local backend demo](docs/local-backend-demo.md). Spring Boot and a disposable PostgreSQL instance passed container startup and regression checks in [GitHub Actions](https://github.com/aminegumi/ai-medication-adherence/actions/runs/48318609823). The standalone AI container was independently verified in [this run](https://github.com/aminegumi/ai-medication-adherence/actions/runs/48317411971).

Authentication on develop remains a placeholder: do not expose this service publicly or use real health data. A separate [authentication migration draft](https://github.com/aminegumi/ai-medication-adherence/pull/119) adds server sessions, reviewed resource access, client changes and a synthetic-only LLM demo; it is not merged. Administrator bootstrap is opt-in and does not reset existing users.

## Quality and limitations
See [test report guide](TEST-REPORTS-README.md) and [quality plan](PAQ.md). Coverage targets in the plan are goals, not verified achieved scores. Before release: validate setup, pin dependencies, evaluate the scoring baseline on appropriate synthetic or authorized data, document limitations, and verify privacy, security, and third-party licenses. Configure API credentials through environment variables only; never commit them.
