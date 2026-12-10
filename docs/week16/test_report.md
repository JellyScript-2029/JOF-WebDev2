# WEBDEV2 Week 18 — Final Test & Verification Report

## 1. Tested Branch & Environment
* **Repository & Branch:** `JellyScript-2029/JOF-WebDev2` on branch `finals`
* **Runtime Stack:** Java 25/27, Apache Maven Wrapper (`.\mvnw.cmd`), Spring Boot `4.0.0`, MySQL `8+` / `26.7.0` (`InnoDB`)
* **Configuration Variables Used (values omitted):** `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `APP_VIEWER_PASSWORD`, `APP_STAFF_PASSWORD`

## 2. Automated Test Suite (`Week16SystemVerificationTest`)
The suite in `src/test/java/com/example/Week16SystemVerificationTest.java` contains **12** automated integration tests:
* **Service Layer & Business Rules (`SVC-01`–`SVC-04`):** 4 tests covering owner CRUD, duplicate microchip `409` rejection, missing pet `404` rejection, invalid vaccination due-date `400` rejection, and in-use owner delete `409` rejection.
* **API, RBAC, CSRF & Session Security (`API-01`–`API-06`):** 6 tests covering anonymous `401`, `viewer` `GET` `200` (including `/api/reports/vaccinations`), `viewer` `POST` and `PATCH` `403` denial, `staff` missing-CSRF `403` denial, Bean Validation `400` with `errors`, and `POST /api/auth/logout` session invalidation.
* **MySQL Transaction Commit & Rollback (`TX-01`–`TX-02`):** 2 tests verifying real commit and forced post-write `ConflictException` rollback across the `@Transactional` service boundary.

### Execution Status Note
* Prior baseline run on Dec 9, 2026 (`docs/week18/evidence/01_maven_test_output.txt`) passed `10/10` before Week 18 security/validation/UI defect fixes (`DEF-WEB-04`–`DEF-WEB-06`) were applied.
* **Action required before final video/submission:** Re-run `.\mvnw.cmd clean verify` against your local MySQL `petclinic_capstone` database and save the updated log to `docs/week18/evidence/01_maven_test_output.txt`, and execute browser UAT (`UAT-01`–`UAT-08`) on `http://localhost:8080/`.

## 3. Remaining Limitations
* Localhost MySQL environment (`petclinic_capstone`) is used for final verification; public cloud hosting is outside the local machine scope.
* Automated tests verify backend and HTTP API layers; browser UI flows (`UAT-01`–`UAT-08`) are verified manually in the browser.
