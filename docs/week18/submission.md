# WEBDEV2 Week 18 — Final Examination Submission

## Release & Repository Identity
* **Student / Contributor:** Jhelianne Figuerres (Solo submission)
* **Course:** Web Development 2 (WEBDEV2) — Final Examination (Outcomes CO7–CO9)
* **Application:** Pet Clinic Tracker (Vanilla HTML/CSS/JavaScript frontend, Spring Boot `4.0.0` REST API, Spring Security, Spring Data JPA, MySQL `8+` / `26.7.0`)
* **Repository URL:** `https://github.com/JellyScript-2029/JOF-WebDev2`
* **Submitted Branch URL:** `https://github.com/JellyScript-2029/JOF-WebDev2/tree/finals`
* **Application Path:** Root project (`pom.xml`, `mvnw`, `mvnw.cmd`, `src/main/java`, `src/main/resources`, `src/test/java`)
* **Related INFOMAN1 Release:** `https://github.com/JellyScript-2029/JOF-InfoMan1/tree/main/week18`

## Unlisted Walkthrough Video & Timestamp Index
* **YouTube Unlisted URL:** `<YOUTUBE_UNLISTED_URL>` *(Replace with unlisted URL after recording final verified release and testing playback in a signed-out/incognito window; never show passwords or secrets)*
* **Timestamp Index:**
  * `00:00` — 1. Project and release identity (problem, student, requirements, repository, `finals` branch, local topology)
  * `01:00` — 2. Architecture & request trace (`vanilla JS` -> `Controller/DTO` -> `Service` -> `Repository/JPA` -> `MySQL` and back, validation, centralized errors)
  * `02:15` — 3. Authenticated browser workflow (login, list/detail, create, update, delete on two resources, relationship selection, filter/sort/pagination, joined report, reload persistence, UI states)
  * `03:30` — 4. Negative and security cases (`400`/`404`/`409`, anonymous `401`, read-only `403` on `POST` and `PATCH`, authorized mutation, logout, CSRF missing-token rejection vs. valid-token success, direct API checks)
  * `04:45` — 5. Business integrity & atomic workflow (successful multi-record transaction, forced post-write failure rollback with zero partial MySQL rows, concurrency handling, `@Transactional` boundary)
  * `06:00` — 6. Testing, fixed defects & release (automated test run & counts, fixed root-cause defects, packaged startup/restart persistence, environment variable names only)
  * `07:15` — 7. Individual defense & known limitations (personal contributions, design tradeoff, root-cause diagnosis, honest limitations)

## Reference Guides & Evidence
* **Setup & Deployment Guide:** `docs/week18/setup.md` and `README.md`
* **API Contract & Integrator Guide:** `docs/week18/api_guide.md`
* **End-User Guide:** `docs/week18/user_guide.md`
* **Technical Defense / Lecture:** `docs/week18/lecture.md`
* **Testing, Defects & Verification:** `docs/week18/test_matrix.md`, `docs/week18/test_report.md`, `docs/week18/defects.md`, and `docs/week18/evidence/`
* **Release-Readiness Audit (Assessment 6):** `docs/week18/readiness.md`

## Known Limitations
* Local packaged deployment targets `http://localhost:8080` and a local MySQL `petclinic_capstone` instance rather than a public cloud host.
* User accounts (`viewer`, `staff`) are provisioned in `SecurityConfig` via environment variables with `BCryptPasswordEncoder` rather than stored in a MySQL `users` table with self-service registration.
* Automated tests verify service, API/security, and MySQL transaction rollback behavior via JUnit/SpringBootTest; browser acceptance scenarios are executed manually against the running application.
