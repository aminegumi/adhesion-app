# AI service: local development and scope

This is a non-clinical educational prototype. Use synthetic data only. Do not send real health information to external providers.

## Architecture
The Spring Boot backend implements fixed-weight adherence scoring and rule-based explanations. The Flask service integrates a third-party ONNX facial-expression model (not a validated measurement of a person's internal emotions) and an external LLM provider. The web/mobile clients are separate. The model weights are not trained or clinically validated in this repository.

## Local smoke test (Python 3.12)
From the repository root:

```bash
python -m venv .venv
# Activate the virtual environment using your shell's usual command.
python -m pip install -r ai-backend/requirements.txt
python -m unittest discover -s ai-backend -p test_smoke.py -v
python ai-backend/together.py
```

The service defaults to 127.0.0.1:5000 with debug disabled. Check / or /health locally. Tests do not require a webcam or a provider API key. The dependency ranges are not a full lockfile.

## Isolated Docker demo

```bash
docker compose -f compose.ai-demo.yml up --build --wait
curl http://127.0.0.1:5000/
docker compose -f compose.ai-demo.yml down
```

This demo binds the host port only to loopback. It does not include third-party model weights, a webcam, a provider credential, or any real data. It verifies startup in degraded/demo mode; it is not the complete application deployment.

## Configuration and security
Set OPENROUTER_API_KEY privately in the server process environment if using the external provider with synthetic data. Never embed keys in mobile or web builds. Direct mobile provider calls must remain disabled until a secure authenticated server-side proxy is implemented. Rotate all previously exposed credentials and review Git history and all branches. Do not expose this service publicly: authentication, request validation, CORS restrictions, privacy and rate limiting require further work.

## Validation scope
The CI smoke checks cover startup and selected HTTP responses without external calls, not model accuracy, clinical validity, actual webcam inference or integration with the full Spring/Angular/Flutter stack. The existing root Compose file is a SonarQube setup, not an end-to-end application deployment.
