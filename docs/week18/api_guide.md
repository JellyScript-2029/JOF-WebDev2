# WEBDEV2 Week 18 — REST API Contract & Integration Guide

**Base URL (Same-Origin):** `http://localhost:8080`  
**Authentication:** Server-side `HttpSession` (`HttpOnly`, `SameSite=Lax` `JSESSIONID` cookie)  
**CSRF Protection:** `CookieCsrfTokenRepository` (`X-XSRF-TOKEN` header required on all `POST`, `PUT`, `PATCH`, `DELETE` requests, including `/api/auth/login` and `/api/auth/logout`).

## 1. Authentication & CSRF Endpoints
| Method & Path | Access | Request Body / Headers | Success Response | Error Responses |
| :--- | :--- | :--- | :--- | :--- |
| `GET /api/auth/csrf` | Public | None | `200 OK`: `{"headerName":"X-XSRF-TOKEN","token":"..."}` | — |
| `GET /api/auth/me` | Public | Session cookie | `200 OK`: `{"authenticated":true,"username":"...","roles":[...]}` | `401 Unauthorized` if anonymous |
| `POST /api/auth/login` | Public | `X-XSRF-TOKEN` + `{"username":"...","password":"..."}` | `200 OK`: user info + rotated session/CSRF | `401` invalid credentials; `403` missing CSRF |
| `POST /api/auth/logout` | Authenticated | `X-XSRF-TOKEN` + session cookie | `200 OK`: `{"authenticated":false,"message":"Logged out successfully."}` | `401` anonymous; `403` missing CSRF |

## 2. Pet Owners Resource (`/api/owners`)
| Method & Path | Role | Request Shape | Success Response | Error Responses |
| :--- | :--- | :--- | :--- | :--- |
| `GET /api/owners` | `VIEWER`, `STAFF` | None | `200 OK`: `[{id, fullName, email, petCount}]` | `401` |
| `GET /api/owners/{id}` | `VIEWER`, `STAFF` | Path `id` (`Long`) | `200 OK`: `{id, fullName, email, petCount}` | `400` bad ID, `401`, `404` |
| `POST /api/owners` | `STAFF` | `PetOwnerRequest`: `{fullName, email}` | `201 Created`: `PetOwnerDTO` | `400` validation, `401`, `403`, `409` duplicate email |
| `PUT /api/owners/{id}` | `STAFF` | `PetOwnerRequest`: `{fullName, email}` | `200 OK`: `PetOwnerDTO` | `400`, `401`, `403`, `404`, `409` duplicate email |
| `DELETE /api/owners/{id}` | `STAFF` | Path `id` (`Long`) | `204 No Content` (empty body) | `401`, `403`, `404`, `409` owner has registered pets |

## 3. Pets Resource (`/api/pets`)
| Method & Path | Role | Parameters / Request Shape | Success Response | Error Responses |
| :--- | :--- | :--- | :--- | :--- |
| `GET /api/pets` | `VIEWER`, `STAFF` | `page` (0), `size` (20, max 100), `sort` (`id\|microchipNumber\|name\|species\|breed`), `direction` (`asc\|desc`), `species` (optional) | `200 OK`: Spring `Page<PetDTO>` (`content`, `totalElements`, `totalPages`, `number`) | `400` invalid sort field, `401` |
| `GET /api/pets/{id}` | `VIEWER`, `STAFF` | Path `id` (`Long`) | `200 OK`: `{id, microchipNumber, name, species, breed, ownerId}` | `400` bad ID, `401`, `404` |
| `POST /api/pets` | `STAFF` | `CreatePetRequest`: `{microchipNumber, name, species, breed?, ownerId?}` | `201 Created` + `Location` header + `PetDTO` | `400` validation, `401`, `403`, `404` missing owner, `409` duplicate microchip |
| `PUT /api/pets/{id}` | `STAFF` | `UpdatePetRequest` (full updatable representation; `microchipNumber`, `name`, `species` required) | `200 OK`: `PetDTO` | `400`, `401`, `403`, `404`, `409` duplicate microchip |
| `PATCH /api/pets/{id}` | `STAFF` | `PatchPetRequest` (partial fields; non-null strings must not be blank) | `200 OK`: `PetDTO` | `400`, `401`, `403`, `404`, `409` duplicate microchip |
| `DELETE /api/pets/{id}` | `STAFF` | Path `id` (`Long`) | `204 No Content` (empty body) | `401`, `403`, `404`, `409` pet has vaccination records |

## 4. Vaccines, Atomic Vaccination Workflow & SQL View Report
| Method & Path | Role | Request Shape | Success Response | Error Responses |
| :--- | :--- | :--- | :--- | :--- |
| `GET /api/vaccines` | `VIEWER`, `STAFF` | None | `200 OK`: `[{id, name, manufacturer}]` | `401` |
| `GET /api/vaccinations` | `VIEWER`, `STAFF` | None | `200 OK`: `[{id, petId, petName, updatedPetBreed, vaccineId, vaccineName, administeredDate, nextDueDate}]` | `401` |
| `POST /api/vaccinations` | `STAFF` | `VaccinationRequest`: `{petId, vaccineId, administeredDate, nextDueDate?, simulateFailureAfterFirstWrite}` | `201 Created`: `VaccinationDTO` (commits `pet_vaccination` insert + `pet.breed` update atomically) | `400` invalid dates, `401`, `403`, `404` missing pet/vaccine, `409` duplicate `(pet, vaccine)` or simulated rollback |
| `GET /api/reports/vaccinations` | `VIEWER`, `STAFF` | None (queries MySQL `vw_pet_vaccination_report`) | `200 OK`: `[{petId, petName, species, breed, microchipNumber, ownerName, ownerEmail, vaccinesReceived, vaccineHistory, latestNextDueDate}]` | `401` |

## 5. Structured Error Shape (`ErrorResponse`)
All handled API errors return JSON without stack traces:
```json
{
  "status": 400,
  "message": "Validation failed",
  "timestamp": "2026-12-10T14:00:00Z",
  "errors": [
    { "field": "email", "message": "Email must be valid" }
  ]
}
```
