"""Synthetic-only benchmark; not clinical validation or a deployed model."""
import argparse
import json
from pathlib import Path
import numpy as np
from sklearn import __version__ as sklearn_version
from sklearn.ensemble import RandomForestClassifier
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import roc_auc_score, average_precision_score, brier_score_loss, log_loss
from sklearn.model_selection import GroupShuffleSplit

FEATURES = ["pastBehavior", "mmas8", "depression", "beliefs", "anxiety", "treatmentComplexity", "temporalPatterns"]
WEIGHTS = np.array([.35, .20, .15, .10, .08, .07, .05])
SEED = 42

def generate(seed=SEED, groups=600, observations=6):
    rng = np.random.default_rng(seed)
    group = np.repeat(np.arange(groups), observations)
    latent = rng.normal(0, .8, groups)[group]
    x = rng.beta(2.5, 2.5, (len(group), len(FEATURES)))
    x = np.clip(x + .09 * latent[:, None], 0, 1)
    # Independent hypothetical data-generating process, not the existing weighted rule.
    logit = (-.2 + 3.1 * (x[:, 0] - .5) + 1.8 * (x[:, 1] - .5)
             + 1.4 * (x[:, 3] - .5) + 1.0 * (x[:, 5] - .5)
             + 2.5 * (x[:, 0] - .5) * (x[:, 6] - .5)
             + .6 * latent + rng.normal(0, .35, len(group)))
    probability = 1 / (1 + np.exp(-logit))
    y = rng.binomial(1, probability)
    return x, y, group

def evaluate(y, probabilities):
    p = np.clip(np.asarray(probabilities), 1e-8, 1 - 1e-8)
    return {name: round(float(value), 6) for name, value in {
        "roc_auc": roc_auc_score(y, p), "average_precision": average_precision_score(y, p),
        "brier": brier_score_loss(y, p), "log_loss": log_loss(y, p)}.items()}

def run(seed=SEED):
    x, y, groups = generate(seed)
    train, test = next(GroupShuffleSplit(n_splits=1, test_size=.25, random_state=seed).split(x, y, groups))
    assert not set(groups[train]).intersection(groups[test])
    assert len(set(y[train])) == len(set(y[test])) == 2
    models = {
        "logistic_regression": LogisticRegression(max_iter=1000, random_state=seed),
        "random_forest": RandomForestClassifier(n_estimators=150, min_samples_leaf=15, random_state=seed, n_jobs=1),
    }
    predictions = {
        "constant_train_prevalence": np.full(len(test), y[train].mean()),
        "fixed_weight_heuristic": x[test] @ WEIGHTS,
    }
    for name, model in models.items():
        model.fit(x[train], y[train])
        predictions[name] = model.predict_proba(x[test])[:, 1]
    result = {
        "scope": "synthetic-only, no clinical or deployment claim",
        "seed": seed, "numpy": np.__version__, "scikit_learn": sklearn_version,
        "train_rows": len(train), "test_rows": len(test),
        "train_groups": len(set(groups[train])), "test_groups": len(set(groups[test])),
        "group_overlap": 0, "test_prevalence": round(float(y[test].mean()), 6),
        "features": FEATURES, "metrics": {name: evaluate(y[test], p) for name,p in predictions.items()},
    }
    return result

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--seed", type=int, default=SEED)
    parser.add_argument("--output", type=Path, default=Path("metrics.json"))
    args = parser.parse_args()
    result = run(args.seed)
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(result, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(result, indent=2))
