# Synthetic ML benchmark

An educational experiment, separate from the live application's fixed-weight scoring. No real patient records, medical decisions, provider calls or pretrained medical models are used.

## Method
Generate 600 artificial groups with six observations each, seven bounded synthetic features and simulated binary outcomes from a separate hypothetical nonlinear process. Split by group (75% train / 25% holdout), avoiding row-level leakage. Compare the fixed-weight score with a prevalence baseline, logistic regression and random forest. Report ROC-AUC, average precision, Brier score and log loss.

```bash
cd ml-evaluation
python -m pip install -r requirements.txt
python -m unittest -v
python benchmark.py --output results/metrics.json
```

The seeded tests check reproducibility and disjoint groups. GitHub Actions records metrics and actual dependency versions. The holdout is not used for model selection. No model is deployed or promoted from this experiment. Performance is conditional on the artificial generator, not evidence of clinical usefulness, fairness or calibration on real outcomes. A future real-data project would need appropriate governance, a clear prediction horizon, external validation and expert review.
