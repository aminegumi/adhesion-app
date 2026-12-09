# Historical regression migration

The full standard Maven suite (excluding the separate legacy Selenium profile) now has its own CI job. Tests that previously expected arbitrary provider calls, fabricated clinical advice, arbitrary assessment answers or unrestricted consent scopes are adapted to the current behavior. Retired provider integration tests are replaced by assertions that all legacy methods fail without network access; the synthetic relay has its own contract tests. Recommendation-generation tests verify the fixed educational examples instead of pretending arbitrary AI output is still supported. Historical Selenium scenarios are not covered by this job.

The CI uses a disposable PostgreSQL service and no real credentials or data. Check the job output before claiming the full suite is green; reports and coverage are archived when available.

## Verified result

The tested revision d539e814c05b6bc80d86364854c526f12abcc18e passed 567 standard Maven tests, with 0 failures, 0 errors and 0 skipped. The [full regression job](https://github.com/aminegumi/ai-medication-adherence/actions/runs/48349368207) completed successfully and PR #123 was merged after all 12 CI jobs passed. The report artifact has finite retention; this record preserves the observed test count. No coverage percentage or end-to-end Selenium result is asserted.
