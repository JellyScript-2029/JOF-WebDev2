# WEBDEV2 Week 16 (F4) — Test Execution Report

- **Date:** December 9, 2026
- **Branch:** `week16` (`JOF-WebDev2`)
- **Runtime Account:** `petclinic_app@localhost` (`SELECT, INSERT, UPDATE, DELETE` only; `hibernate.ddl-auto=validate`)

## Summary of Automated & Browser UAT Execution
- **Total Automated Tests (`Week16SystemVerificationTest`):** 10
- **Passed:** 10 | **Failed:** 0 | **Skipped:** 0
  - **Service Layer Tests (`SVC-01`–`SVC-03`):** 3/3 passed
  - **API & Spring Security Tests (`API-01`–`API-05`):** 5/5 passed
  - **MySQL Transaction Commit/Rollback Tests (`TX-01`–`TX-02`):** 2/2 passed
- **Browser UAT Verification:** Verified end-to-end login (`viewer` and `staff`), species filtering, pagination, two-resource CRUD (`Pet` and `PetOwner`), atomic vaccination submission, CSRF protection, and sign-out invalidation against live MySQL 26.7.0.

## Evidence Artifacts
- `docs/week16/evidence/01_maven_test_output.txt` — Full `./mvnw test` execution log showing `Tests run: 10, Failures: 0, Errors: 0`.
- `docs/week16/evidence/02_browser_uat_workflow.png` — Live browser verification of complete `staff` CRUD and vaccination workflow.