# WEBDEV2 Week 18 — Maintainer Setup, Packaged Build & Run Guide

## 1. Prerequisites
* **JDK:** Java 25 or higher (`pom.xml` targets `<java.version>25</java.version>`)
* **Build Tool:** Included Maven Wrapper (`.\mvnw.cmd` on Windows, `./mvnw` on macOS/Linux)
* **Database:** MySQL `8.0.16+` / `26.7.0` (`InnoDB`, `utf8mb4_unicode_ci`)

## 2. Database Installation Order (Admin Connection)
Execute the SQL scripts from `JOF-InfoMan1/week18/release/` in order using a MySQL administrator connection:
1. `CREATE DATABASE IF NOT EXISTS petclinic_capstone CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;`
2. `schema.sql` — Creates `pet_owner`, `vaccine`, `pet`, `pet_vaccination` with PKs, UNIQUE keys, FKs, and CHECK constraints.
3. `seed.sql` — Inserts the deterministic fictional dataset (3 owners, 3 vaccines, 4 pets, 4 vaccination records).
4. `views.sql` — Creates `vw_pet_vaccination_report`.
5. `access_control.sql` — After substituting local passwords outside Git, provisions `'petclinic_app'@'localhost'` (`SELECT, INSERT, UPDATE, DELETE` only; zero DDL privileges) and `'petclinic_report'@'localhost'` (`SELECT` on `vw_pet_vaccination_report` only).

## 3. Environment Configuration (Names Only — No Secrets Committed)
Copy `src/main/resources/application.properties.example` conceptually or export the following environment variables in your shell:
* `DB_URL` (default: `jdbc:mysql://localhost:3306/petclinic_capstone?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`)
* `DB_USERNAME` (default: `petclinic_app`)
* `DB_PASSWORD` (required: local password for `petclinic_app`)
* `APP_VIEWER_PASSWORD` (required at app startup: local password for `viewer`)
* `APP_STAFF_PASSWORD` (required at app startup: local password for `staff`)

## 4. Build, Automated Verification & Packaged Startup
```powershell
# 1. Set runtime environment variables
$env:DB_URL = "jdbc:mysql://localhost:3306/petclinic_capstone?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USERNAME = "petclinic_app"
$env:DB_PASSWORD = "<YOUR_LOCAL_APP_PASSWORD>"
$env:APP_VIEWER_PASSWORD = "<YOUR_LOCAL_VIEWER_PASSWORD>"
$env:APP_STAFF_PASSWORD = "<YOUR_LOCAL_STAFF_PASSWORD>"

# 2. Build JAR and run full automated test suite
.\mvnw.cmd clean verify

# 3. Start the packaged executable JAR
java -jar target\taskmanager-0.0.1-SNAPSHOT.jar
```

## 5. Smoke Test & Troubleshooting
* **Liveness Check:** `GET http://localhost:8080/actuator/health` returns `200 OK` (`{"status":"UP"}`).
* **UI Check:** Open `http://localhost:8080/` in a browser, verify anonymous requests to `/api/pets` return `401`, sign in as `viewer` or `staff`, and verify persisted rows.
* **Troubleshooting:**
  * `Missing required APP_VIEWER_PASSWORD or APP_STAFF_PASSWORD` — Export both `APP_VIEWER_PASSWORD` and `APP_STAFF_PASSWORD` in the shell launching the JAR.
  * `Access denied for user 'petclinic_app'@'localhost'` (`ErrorCode 1045`) — Verify `DB_PASSWORD` matches the MySQL grant for `'petclinic_app'@'localhost'`.
  * `Schema-validation: missing table/column` — Ensure `schema.sql` and `views.sql` from `JOF-InfoMan1/week18/release/` were applied before startup (`spring.jpa.hibernate.ddl-auto=validate` intentionally refuses to mutate tables).
