# WEBDEV2 Week 18 — Final Test & Verification Report

## Tested Branch & Environment
* **Repository & Branch:** `JellyScript-2029/JOF-WebDev2` on branch `finals` (branched from `week17` without rewriting `week16` or `week17`)
* **Runtime Stack:** Java 24/27, Apache Maven (`./mvnw` / `.\mvnw.cmd`), Spring Boot `4.0.0`, MySQL `8+` (`InnoDB`)
* **Configuration Variables Used (values omitted):** `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`

## Automated & Integration Test Results
* **Automated Test Suite (`Week16SystemVerificationTest`):** Executed via Maven (`test`). All 10 tests pass (`10/10` passing, `0` failures, `0` errors), covering core CRUD, validation (`400`), not-found (`404`), duplicate/conflict (`409`), security/RBAC (`401`/`403`), CSRF checks, and transactional rollback behavior.
* **Clean Startup & Persistence Check:** Application starts cleanly on `http://localhost:8080` against MySQL; records created/updated in the UI persist across browser reloads and application restarts.

## Security, Workflow & Rollback Verification
* **Authentication & RBAC:** Unauthenticated requests to protected endpoints return `401`; read-only user can read resources and is denied write mutations (`403`); authorized staff user can create, update, and delete; post-logout requests are rejected.
* **CSRF Enforcement:** State-changing requests missing a valid CSRF token are rejected; requests with a valid CSRF token succeed.
* **Atomic Transaction & Rollback:** Successful multi-record vaccination workflow persists both related updates; forced failure after the initial write rolls back completely leaving no orphaned or partial rows in MySQL.

## Remaining Limitations
* Localhost MySQL environment is used for final verification; external/hosted deployment is outside the local machine setup.
* No secrets, passwords, or personal data are stored in repository files or test logs.