# WEBDEV2 — Week 13 Checkpoint: Feature Slice F1 (MySQL-Backed Read Flow)

## 1. Feature Slice Scope
- **Student:** Jhelianne Figuerres
- **Branch:** `week13` (branched from `week11`)
- **Backend Stack:** Spring Boot `4.0.0`, Java `27`, Spring Data JPA / Hibernate `7.1.8.Final`, MySQL `26.7.0` (`petclinic_capstone`)
- **Frontend Stack:** Vanilla HTML5, CSS3, and ES6 `fetch()` served from `src/main/resources/static/`

## 2. Implemented & Verified Components
- **Backend Configuration & Domain:**
  - `src/main/resources/application.properties` & `application.properties.example` — Externalized JDBC URL, username, and `${DB_PASSWORD:}` with `spring.jpa.hibernate.ddl-auto=validate`.
  - Clean Pet Clinic JPA domain (`PetOwner`, `Pet`, `Vaccine`, `PetVaccination`), repositories, `PetService`, `PetController`, and `GlobalExceptionHandler`.
- **Frontend Read Interface (`src/main/resources/static/`):**
  - `index.html` — Registered pets list with species filter dropdown, detail inspection panel, and single-ID lookup form.
  - `styles.css` — Responsive two-column layout and status/error visual indicators.
  - `app.js` — Asynchronous `fetch()` client handling loading, loaded, empty, `404` not-found, and network failure states safely via `textContent`.
- **Documentation (`docs/week13/`):**
  - `docs/week13/lecture.md`
  - `docs/week13/checkpoint.md`
  - `docs/week13/evidence/` (browser UI screenshots/Network captures and API-vs-SQL read output)

## 3. End-to-End Verification Checklist
1. **Startup Validation:** `./mvnw spring-boot:run` with `$env:DB_PASSWORD` scans 4 JPA repositories, validates all 4 tables in `petclinic_capstone`, and starts Tomcat on `http://localhost:8080/`.
2. **List & Detail Read:** Opening `http://localhost:8080/` loads all 4 seeded pets (`Mochi`, `Biscoff`, `Koda`, `Luna`) via `GET /api/pets?page=0&size=20`, and clicking any pet loads its full record via `GET /api/pets/{id}`.
3. **Empty State:** Filtering by `Bird` displays `"No Bird pets found."` with HTTP `200`.
4. **Error Handling (`404` & Offline):** Looking up ID `999` displays `"Pet #999 was not found (404)."` (`404` in DevTools Network), and reloading while Spring Boot is stopped catches the network failure cleanly without crashing the UI.