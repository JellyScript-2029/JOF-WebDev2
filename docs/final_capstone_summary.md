# WEBDEV2 Capstone Week 18 — Final System Summary & Defense Notes

**Developer:** Jhelianne Figuerres  
**Course:** Web Development 2 (WEBDEV2)  
**Application:** Pet Clinic Tracker (`Spring Boot 4.0.0`, `Spring Security`, `Spring Data JPA`, `MySQL 8+`)  
**Repository:** `https://github.com/JellyScript-2029/JOF-WebDev2`

## 1. End-to-End Architecture Delivered
* **Backend API & Persistence:** Layered Spring Boot REST API (`Controller` -> `Service` -> `Repository` -> `MySQL`) supporting paginated/filtered pet queries (`/api/pets`), owner directory (`/api/owners`), and centralized `@RestControllerAdvice` JSON error responses (`400`, `401`, `403`, `404`, `409`).
* **Authentication, RBAC & CSRF:** Session-based Spring Security separating read-only `viewer` access from full-CRUD `staff` access, with `CookieCsrfTokenRepository` protecting all state-changing `POST`, `PUT`, and `DELETE` endpoints.
* **ACID Workflow & Automated Verification:** `@Transactional` vaccination recording verified by a 10-test integration suite (`Week16SystemVerificationTest`) and live browser execution on `http://localhost:8080`.

## 2. Final Reflection
Building the full stack from relational schema design through Spring Security and frontend fetch integration highlighted how backend constraints, HTTP status codes, and CSRF headers work together to keep user workflows safe and predictable.