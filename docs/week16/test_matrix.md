# WEBDEV2 Week 18 — Final System & Acceptance Test Matrix

**Branch:** `finals` (`JOF-WebDev2`)  
**Stack:** Spring Boot `4.0.0`, Spring Security, Spring Data JPA, MySQL `8+` (`petclinic_app`)

## A. Automated Service, API/Security & MySQL Transaction Tests (`Week16SystemVerificationTest.java`)

| ID | Category | Method | Input / Precondition | Expected Outcome | Evidence |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **SVC-01** | Service CRUD | `svc01_createAndRetrieveOwner_succeeds` | Valid `PetOwnerRequest` via `PetOwnerService.create` | Owner persisted with generated ID and retrieved by ID | `Week16SystemVerificationTest` |
| **SVC-02** | Service Conflict | `svc02_createPetWithDuplicateMicrochip_throwsConflictException` | `CreatePetRequest` reusing existing `microchipNumber` | Throws `DuplicateMicrochipException` (`409` in API) | `Week16SystemVerificationTest` |
| **SVC-03** | Service Lookup | `svc03_getNonExistentPet_throwsNotFoundException` | `petService.findById(999999L)` | Throws `ResourceNotFoundException` (`404` in API) | `Week16SystemVerificationTest` |
| **SVC-04** | Business Rules | `svc04_rejectsVaccinationWithDueDateBeforeAdministeredDate_andRejectsInUseOwnerDelete` | `nextDueDate < administeredDate`; delete owner with pets | Throws `BadRequestException` (`400`) and `ConflictException` (`409`) | `Week16SystemVerificationTest` |
| **API-01** | Security AuthN | `api01_anonymousRequestToProtectedPets_returns401` | Unauthenticated `GET /api/pets` | `401 Unauthorized` JSON (`{"status":401,...}`) | `Week16SystemVerificationTest` |
| **API-02** | Security RBAC | `api02_viewerCanReadPetsAndReport_returns200` | Signed-in `viewer` `GET /api/pets` & `GET /api/reports/vaccinations` | `200 OK` with `content` and `vaccinesReceived` | `Week16SystemVerificationTest` |
| **API-03** | Security RBAC | `api03_viewerAttemptingPostOrPatchWithCsrf_returns403` | Signed-in `viewer` + valid CSRF `POST /api/owners` and `PATCH /api/pets/{id}` | `403 Forbidden` on both `POST` and `PATCH` | `Week16SystemVerificationTest` |
| **API-04** | Security CSRF | `api04_staffMutationWithoutCsrf_returns403` | Signed-in `staff`, omitted `X-XSRF-TOKEN` on `POST /api/owners` | `403 Forbidden` blocked by CSRF filter | `Week16SystemVerificationTest` |
| **API-05** | Bean Validation | `api05_staffValidationFailureWithCsrf_returns400` | Signed-in `staff` + valid CSRF, blank name & bad email | `400 Bad Request` JSON containing `"errors"` array | `Week16SystemVerificationTest` |
| **API-06** | Session Logout | `api06_logoutInvalidatesSessionAndBlocksSubsequentRead` | `POST /api/auth/logout` with valid CSRF, then `GET /api/pets` | Logout `200 OK`; subsequent `GET /api/pets` returns `401` | `Week16SystemVerificationTest` |
| **TX-01** | MySQL Commit | `tx01_atomicVaccinationCommit_persistsRecordAndUpdatesPet` | `POST /api/vaccinations` (`simulateFailureAfterFirstWrite: false`) on temp pet | `201 Created`; `pet_vaccination` increments +1 and `pet.breed` gains `[Vaccinated]` | `Week16SystemVerificationTest` |
| **TX-02** | MySQL Rollback | `tx02_atomicVaccinationSimulatedFailure_rollsBackWithZeroSideEffects` | `POST /api/vaccinations` (`simulateFailureAfterFirstWrite: true`) on temp pet | `409 Conflict`; `pet_vaccination` count and `pet.breed` match before-state | `Week16SystemVerificationTest` |

## B. Browser Acceptance Scenarios (Manual UAT Checklist)

| ID | Scenario | Steps in Browser (`http://localhost:8080/`) | Expected Browser & MySQL Outcome |
| :--- | :--- | :--- | :--- |
| **UAT-01** | Anonymous & Login | Load `/` signed out, verify lists cleared; sign in as `viewer` then `staff` | Signed-out shows `401` prompt; `viewer` sees read-only view; `staff` unlocks CRUD forms |
| **UAT-02** | List, Detail, Filter, Sort & Pagination | Filter by `Dog`, sort by `name,asc`, page `Previous`/`Next`, click `View` and inspect ID `999` | Displays matching pets, single-pet `<dl>` detail, empty filter message, and `404` on ID `999` |
| **UAT-03** | Create & Persist Across Reload | As `staff`, create Owner and Pet selecting Owner from API dropdown; reload browser | `201 Created` (Owner) & `201 Created` (Pet); rows remain after page reload & JAR restart |
| **UAT-04** | Update & Field Validation | Edit Pet (`PUT`), submit invalid/blank Owner email (`400`) and duplicate microchip (`409`) | Displays field-level `errors` without wiping form inputs; valid edit persists |
| **UAT-05** | Delete Policy Enforcement | Try deleting an Owner with pets and a Pet with vaccinations; then delete an unlinked Pet | Linked deletes return `409 Conflict`; unlinked Pet delete returns `204 No Content` and updates pagination |
| **UAT-06** | Joined SQL View Report | View **Joined Vaccination Summary Report** (`vw_pet_vaccination_report`) before & after vaccination | Report table reflects updated `vaccinesReceived`, `vaccineHistory`, and `latestNextDueDate` |
| **UAT-07** | Atomic Transaction & Rollback UI | Submit vaccination with `simulateFailure` unchecked (commit), then checked (rollback) | Success commits & updates report; checked failure returns `409` with zero partial MySQL rows |
| **UAT-08** | Logout, Direct API Check & Responsive View | Sign out, verify workspace clears and `/api/pets` returns `401`; resize viewport to mobile width | Session invalidated; layout stacks cleanly in single column with keyboard focus outlines |
