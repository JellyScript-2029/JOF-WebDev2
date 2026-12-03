# WEBDEV2 — Week 13 Lecture Notes: MySQL Persistence & Vanilla JS Read Interface

## 1. Transitioning from In-Memory/Auto-DDL to Authoritative MySQL Persistence
- **Single Source of Truth:** Instead of letting Hibernate generate or modify tables (`ddl-auto=update`), the `petclinic_capstone` database is created and seeded externally via SQL scripts (`schema.sql` and `seed.sql` from `INFOMAN1`).
- **Schema Validation on Startup:** Setting `spring.jpa.hibernate.ddl-auto=validate` forces Hibernate to inspect MySQL metadata at boot and verify that JPA entity mappings (`PetOwner`, `Pet`, `Vaccine`, `PetVaccination`) match existing table columns, types, and constraints without mutating the schema.
- **Domain Isolation:** Pruning leftover Week 8/9 practice entities and startup seeders (`Week9DataSeeder`, `Course`, `Department`, `User`) ensured Spring Data JPA scans only the 4 capstone repositories and validates cleanly against `petclinic_capstone`.

## 2. Externalized Configuration & Secret Hygiene
- Database connection settings in `src/main/resources/application.properties` use Spring placeholder syntax (`${DB_URL:...}`, `${DB_USERNAME:root}`, `${DB_PASSWORD:}`) so credentials are injected via runtime environment variables (`$env:DB_PASSWORD`) rather than hardcoded in tracked files.
- `src/main/resources/application.properties.example` documents all required configuration keys safely for local reproduction.

## 3. Same-Origin Static Frontend (`index.html`, `styles.css`, `app.js`)
- Serving static frontend assets directly from `src/main/resources/static/` on port `8080` keeps API requests (`GET /api/pets` and `GET /api/pets/{id}`) same-origin, avoiding unnecessary cross-origin complexity during local development while preserving explicit CORS rules in `WebConfig` for separate frontend origins.
- **Explicit UI State Handling in `app.js`:**
  - **Loading State:** Displays `"Loading pets..."` or `"Loading pet #<id>..."` while `fetch()` awaits the HTTP response.
  - **Loaded State:** Renders returned records into interactive list buttons and populates the detail definition grid (`Pet ID`, `Name`, `Species`, `Breed`, `Microchip`, `Owner`).
  - **Empty State:** Filters cleanly (`GET /api/pets?page=0&size=20&species=Bird`) and displays `"No Bird pets found."` when `content` is empty.
  - **Error & Not-Found States:** Inspects `response.ok` and `response.status` to display `"Pet #999 was not found (404)."` on HTTP `404` and catches network errors when the backend is unreachable.
- **XSS-Safe DOM Rendering:** All API values are inserted using `document.createElement()` and `.textContent` rather than `innerHTML`.