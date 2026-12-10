# WEBDEV2 Week 14 (F2) — Forms, Validation, Delete Policy & Atomic Workflow

## 1. Form / API Data Flow & `PUT` vs. `PATCH` Distinction
- Vanilla JS forms (`app.js`) prevent default browser submission (`e.preventDefault()`), disable the submit button until `finally`, preserve user input on error, and route all mutations through `request(path, options)`.
- `PUT /api/pets/{id}` and `PUT /api/owners/{id}` replace the full updatable representation (`UpdatePetRequest` / `PetOwnerRequest`), whereas `PATCH /api/pets/{id}` updates only the provided fields.
- `request()` inspects `response.status === 204` before calling `response.json()` so `DELETE` responses do not throw JSON parsing errors.

## 2. Three-Layer Validation & Delete Policy
- **Client UI:** HTML attributes (`required`, `type="email"`) provide quick UX feedback.
- **Server Bean Validation:** `@Valid` on `CreatePetRequest`, `UpdatePetRequest`, `PetOwnerRequest`, and `VaccinationRequest` returns structured `400 Bad Request` JSON (`ErrorResponse` with `fieldErrors`).
- **MySQL Constraints:** `uq_pet_microchip`, `uq_pet_owner_email`, `fk_pet_owner`, `uk_pet_vaccine`, and `chk_pv_due_date` act as the final storage-layer guardrail (`409 Conflict` via `GlobalExceptionHandler`).
- **Delete Policy:** Deleting a `PetOwner` with registered pets returns `409 Conflict` (`fk_pet_owner` RESTRICT) rather than cascading historical records.

## 3. Atomic Service Transaction (`VaccinationService.recordVaccination`)
- Acquires a pessimistic lock (`SELECT ... FOR UPDATE`) on the target `Pet`, inserts `PetVaccination` (`saveAndFlush`), updates `Pet.breed`, and rolls back completely if a post-write failure (`simulateFailureAfterFirstWrite`) or constraint error occurs.
