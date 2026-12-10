# WEBDEV2 Week 16 (F4) — Test Strategy, Rollback Validity & Root-Cause Diagnosis

## 1. Test-Layer Choices & Limitations
- **Service Tests (`SVC-01`–`SVC-04`):** Exercise `PetOwnerService`, `PetService`, and `VaccinationService` business rules (duplicate microchip `409`, missing ID `404`, invalid due date `400`, in-use owner delete `409`).
- **API & Security Tests (`API-01`–`API-06`):** Use `HttpClient` against `@SpringBootTest(webEnvironment = RANDOM_PORT)` with full Spring Security filter chain & CSRF enabled (`CookieCsrfTokenRepository`), proving `401` anonymous denial, `403` `viewer` `POST`/`PATCH` denial, `403` missing CSRF, `400` Bean Validation errors, and `POST /api/auth/logout` session invalidation.
- **MySQL Integration Tests (`TX-01`–`TX-02`):** Run against live MySQL `petclinic_capstone` without `@Transactional` on the test methods so assertions cross the real Spring `@Transactional` proxy boundary and inspect committed/rolled-back database state independently.

## 2. Avoiding the `@Transactional` Test False-Positive Trap
- Annotating a rollback integration test with `@Transactional` causes Spring TestContext to wrap the test in an outer transaction and roll back regardless of production behavior. Leaving `tx01` and `tx02` non-transactional forces `VaccinationService.recordVaccination` to commit (`tx01`) or roll back (`tx02`) on its own transaction boundary before test assertions query `petVaccinationRepository` and `petRepository`.

## 3. Root-Cause Diagnosis & Configuration Hygiene
- Diagnosed and fixed `DEF-WEB-04` (`PATCH /api/pets/{id}` missing `hasRole("STAFF")` in `SecurityConfig.java`), `DEF-WEB-05` (`app.js` `simulateFailure` field mismatch + `styles.css` class mismatch), and `DEF-WEB-06` (`UpdatePetRequest` `PUT` validation, sort allow-listing, and `application-test.properties` test isolation).
- Secrets are externalized (`DB_PASSWORD`, `APP_VIEWER_PASSWORD`, `APP_STAFF_PASSWORD`) and never logged in stack traces (`GlobalExceptionHandler` returns sanitized `ErrorResponse` JSON).
