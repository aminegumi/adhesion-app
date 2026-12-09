# AI service: local development and scope

This is a non-clinical educational prototype. Use synthetic data only. Do not send real health information to external providers.

## Architecture
The Spring Boot backend implements fixed-weight adherence scoring and rule-based explanations. The historical Flask/ONNX code is retained for review; the current local service exposes only status and health. All five legacy camera, emotion and free-text AI paths return 410. The authenticated Java synthetic relay is the only supported provider path. Model weights are not trained or clinically validated in this repository.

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

This demo binds the host port only to loopback. It does not include third-party model weights, a webcam, a provider credential, or any real data. It verifies status-only startup; it is not the complete application deployment.

## Configuration and security
Do not configure a provider key for Flask. If evaluating the optional fixed synthetic scenarios, configure the Java relay as described in [authentication documentation](authentication-migration.md). Never embed provider keys in clients. Direct mobile provider calls remain disabled. Rotate all previously exposed credentials and review Git history and all branches. Do not expose this service publicly: authentication, request validation, CORS restrictions, privacy and rate limiting require further work.

## Validation scope
The CI smoke tests verify the exact seven-route Flask inventory, health without a camera, and that all retired endpoints reject requests without contacting a provider. They do not evaluate model accuracy, clinical validity, webcam inference or full client integration. The existing root Compose file is a SonarQube setup, not an end-to-end application deployment.
