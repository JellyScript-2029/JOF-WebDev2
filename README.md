# Pet Clinic Tracker — Full-Stack Capstone System (WEBDEV2)

**Developer:** Jhelianne Figuerres  
**Stack:** Java 25/27, Spring Boot 4.0.0, Spring Security (Session + CSRF), Spring Data JPA / Hibernate, MySQL 8+ (`InnoDB`), Vanilla HTML/CSS/JavaScript  
**Related INFOMAN1 Release:** `https://github.com/JellyScript-2029/JOF-InfoMan1/tree/main/week18`

## 1. Key Features
* **Role-Based Access Control (RBAC) & CSRF Protection:**
  * `viewer` (`ROLE_VIEWER`) — Read-only access (`GET /api/pets`, `GET /api/owners`, `GET /api/vaccines`, `GET /api/vaccinations`, `GET /api/reports/vaccinations`).
  * `staff` (`ROLE_STAFF`, `ROLE_VIEWER`) — Full CRUD + atomic vaccination workflow (`POST`, `PUT`, `PATCH`, `DELETE` protected by `X-XSRF-TOKEN` and `HttpOnly` `JSESSIONID` session cookie).
* **Two-Resource CRUD, Detail Lookup, Pagination & Validation:**
  * Paginated/sorted/filtered pet management (`/api/pets`), single-record detail inspection (`/api/pets/{id}`), owner directory (`/api/owners`), and centralized `@RestControllerAdvice` JSON error responses (`400`, `401`, `403`, `404`, `409`, `500`).
* **Atomic Vaccination Workflow (`@Transactional` + `FOR UPDATE`) & Joined SQL Report:**
  * Records vaccinations in `pet_vaccination` and updates `pet` breed/status atomically, rolling back completely on failure, plus live summary reporting from `vw_pet_vaccination_report`.

## 2. Environment Variables (No Hardcoded Secrets)
Set these environment variables in your local shell before running the application:
* `DB_URL` — JDBC URL (default: `jdbc:mysql://localhost:3306/petclinic_capstone?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`)
* `DB_USERNAME` — Least-privilege MySQL runtime user (default: `petclinic_app`)
* `DB_PASSWORD` — Local password provisioned for `petclinic_app`
* `APP_VIEWER_PASSWORD` — Local password for the in-memory `viewer` account (BCrypt-hashed at startup)
* `APP_STAFF_PASSWORD` — Local password for the in-memory `staff` account (BCrypt-hashed at startup)

## 3. Quick Start (PowerShell)
```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/petclinic_capstone?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USERNAME = "petclinic_app"
$env:DB_PASSWORD = "<YOUR_LOCAL_APP_PASSWORD>"
$env:APP_VIEWER_PASSWORD = "<YOUR_LOCAL_VIEWER_PASSWORD>"
$env:APP_STAFF_PASSWORD = "<YOUR_LOCAL_STAFF_PASSWORD>"

# Build and run automated tests (uses test profile credentials for Spring Security accounts)
.\mvnw.cmd clean verify

# Run the packaged application
java -jar target\taskmanager-0.0.1-SNAPSHOT.jar
```

## 4. Week 18 Documentation Index
* `docs/week18/submission.md` — Final release identity, video timestamp index, and guide links
* `docs/week18/setup.md` — Maintainer installation, build, smoke-test, and troubleshooting guide
* `docs/week18/api_guide.md` — Integrator REST API contract, DTOs, status codes, and CSRF flow
* `docs/week18/user_guide.md` — End-user UI workflow, validation, and role behavior guide
* `docs/week18/lecture.md` — Architecture trace, security, transaction, testing, and diagnosis defense
* `docs/week18/test_matrix.md` & `docs/week18/test_report.md` — Automated and browser UAT coverage
* `docs/week18/defects.md` — Root-cause defects fixed across the release
* `docs/week18/readiness.md` — Ongoing Assessment 6 release-readiness audit
