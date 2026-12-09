# Numerical evaluation of the adherence score

The implementation is a manually weighted rule, not a trained or clinically validated model.
The seven normalized components have weights 0.35, 0.20, 0.15, 0.10, 0.08, 0.07 and 0.05 respectively.
The weighted sum is bounded in [0,1]. Missing or non-finite inputs to the scoring function use 0.5; out-of-range values are clipped. These are engineering conventions, not clinically established imputations.

## Reproduce
```bash
mvn -B -Dtest=WeightedAdherenceScoreTest test
```

The seeded synthetic suite checks normalization, extreme values, invalid inputs, numerical bounds and coordinate-wise monotonicity on 1,000 generated vectors. It does not estimate accuracy, discrimination, calibration or clinical utility.

## Known limitations in upstream feature construction

- The existing service treats absent PHQ-9 and GAD-7 values as no symptoms.
- Pending doses can inflate the existing data-availability indicator; no observed dose is not evidence of adherence.
- The BMQ necessity/concerns split is approximated from a total rather than measured subscales.
- The existing confidence field is a heuristic, not a confidence interval or calibrated uncertainty.
- Weights and risk thresholds are not fitted or validated against independent outcomes.

These issues require a separately agreed feature specification and an appropriately governed evaluation dataset before interpreting the output as a probability. Use synthetic data for development; do not send patient information to external providers.
