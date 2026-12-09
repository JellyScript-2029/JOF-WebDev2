# WEBDEV2 Week 16 (F4) — System & Integration Test Matrix

**Student:** Jhelianne Figuerres (`JOF-WebDev2`, branch `week16`)  
**Stack:** Spring Boot 4 / Spring Security / Spring Data JPA / MySQL 26.7.0 (`petclinic_app`)

| Test ID | Category | Test Method / Scenario | Input / Request | Expected Outcome | Actual Outcome | Status |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **SVC-01** | Service CRUD | `svc01_createAndRetrieveOwner_succeeds` | Valid `PetOwnerRequest` via `PetOwnerService` | Owner persisted with generated ID and retrievable | Persisted & fetched cleanly | **PASS** |
| **SVC-02** | Service Conflict | `svc02_createPetWithDuplicateMicrochip_throwsConflictException` | `PetRequest` reusing existing `microchipNumber` | Throws `DuplicateResourceException` (maps to HTTP `409`) | `DuplicateResourceException` thrown | **PASS** |
| **SVC-03** | Service Lookup | `svc03_getNonExistentPet_throwsNotFoundException` | `getPetById(999999L)` | Throws `ResourceNotFoundException` (maps to HTTP `404`) | `ResourceNotFoundException` thrown | **PASS** |
| **API-01** | Security AuthN | `api01_anonymousRequestToProtectedPets_returns401` | `GET /api/pets` unauthenticated | HTTP `401 Unauthorized` JSON payload | `401` JSON returned | **PASS** |
| **API-02** | Security RBAC | `api02_viewerCanReadPets_returns200` | `GET /api/pets` as `ROLE_VIEWER` | HTTP `200 OK` with paginated `content` array | `200 OK` returned | **PASS** |
| **API-03** | Security RBAC | `api03_viewerAttemptingMutationWithCsrf_returns403` | `POST /api/owners` as `ROLE_VIEWER` + valid CSRF | HTTP `403 Forbidden` JSON payload | `403 Forbidden` returned | **PASS** |
| **API-04** | Security CSRF | `api04_staffMutationWithoutCsrf_returns403` | `POST /api/owners` as `ROLE_STAFF` without `X-XSRF-TOKEN` | HTTP `403 Forbidden` JSON payload | `403 Forbidden` returned | **PASS** |
| **API-05** | Validation | `api05_staffValidationFailureWithCsrf_returns400` | `POST /api/owners` with blank name & bad email | HTTP `400 Bad Request` field error response | `400 Bad Request` returned | **PASS** |
| **TX-01** | Transaction Commit | `tx01_atomicVaccinationCommit_persistsRecordAndUpdatesPet` | `POST /api/pets/{id}/vaccinations` (`vaccineId=1`) | HTTP `201 Created`; `pet_vaccination` count increments by 1 | `201 Created`; committed & cleaned up | **PASS** |
| **TX-02** | Transaction Rollback | `tx02_atomicVaccinationInvalidVaccine_rollsBackWithZeroSideEffects` | `POST /api/pets/{id}/vaccinations` (`vaccineId=999999`) | HTTP `404 Not Found`; zero rows inserted, `breed` unchanged | `404 Not Found`; full rollback confirmed | **PASS** |