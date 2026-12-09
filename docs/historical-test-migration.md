# Historical regression migration

The full standard Maven suite (excluding the separate legacy Selenium profile) now has its own CI job. Tests that previously expected arbitrary provider calls, fabricated clinical advice, arbitrary assessment answers or unrestricted consent scopes are adapted to the current behavior. Retired provider integration tests are replaced by assertions that all legacy methods fail without network access; the synthetic relay has its own contract tests. Recommendation-generation tests verify the fixed educational examples instead of pretending arbitrary AI output is still supported. Historical Selenium scenarios are not covered by this job.

The CI uses a disposable PostgreSQL service and no real credentials or data. Check the job output before claiming the full suite is green; reports and coverage are archived when available.
