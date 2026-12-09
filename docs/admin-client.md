# Administration client — local synthetic demo

This migration removes hard-coded statistics, obsolete endpoints and advertised default credentials. The dashboard displays actual counts from account and catalog responses. The account list supports reversible activation/deactivation; clinical records are read only through the two consent-checked admin routes. Global clinical profiles and invented analytics are not exposed. The test catalog is read-only in this UI; mutation of definitions is intentionally not offered pending a safe versioning workflow.

## Run locally

Start the backend with the existing isolated Compose setup and an explicitly configured demo administrator. Set APP_BOOTSTRAP_ADMIN_EMAIL and APP_BOOTSTRAP_ADMIN_PASSWORD for the backend process (minimum 12 characters). The administrator must be created on a disposable demo database; existing accounts are not reset.

From adhesion-admin-angular, run npm ci and npm start. Open http://localhost:4200. Only use fictional accounts.

The admin-browser CI job creates two fictional user accounts, tests actual counts, consent denial and allowed empty records, reversible activation, catalog access and logout. Screenshots are saved from Chromium. No live model or medical data is used. See the latest successful run before claiming verified results.
