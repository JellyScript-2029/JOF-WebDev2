# WEBDEV2 Week 17 (F5) — Deployment Topology, Portability & UAT Analysis

## 1. Deployment Topology & Cookie / Origin Decisions
- Vanilla HTML/CSS/JS static assets (`src/main/resources/static/`) are served by Spring Boot on the same origin (`http://localhost:8080`) as the `/api/**` REST endpoints. Same-origin hosting keeps `HttpOnly` `JSESSIONID` and `XSRF-TOKEN` cookies `SameSite=Lax` without cross-origin credential complexity, while `WebConfig` explicitly scopes CORS to `http://localhost:3000` if a separate dev origin is used.

## 2. Schema Release Strategy & Secret Separation
- Schema DDL (`JOF-InfoMan1/week17/release/schema.sql`) and grants (`access_control.sql`) are installed by the maintainer before startup.
- Spring Boot connects as `'petclinic_app'@'localhost'` (`SELECT, INSERT, UPDATE, DELETE` only) with `spring.jpa.hibernate.ddl-auto=validate`, and reads `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `APP_VIEWER_PASSWORD`, and `APP_STAFF_PASSWORD` from environment variables.

## 3. UAT Finding & Recovery Limitations
- **Finding:** Pre-release UAT uncovered leaked passwords in `README.md`, hardcoded fallback passwords in `SecurityConfig.java`, and the `app.js` `simulateFailure` mismatch. All were resolved before finalizing the packaged JAR (`.\mvnw.cmd clean verify`).
- **Recovery Limitation:** Tested on a local packaged JAR + local MySQL `8+` (`petclinic_capstone` and `petclinic_capstone_restore_check`); remote cloud deployment with TLS termination is out of scope for this local environment.
