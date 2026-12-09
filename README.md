# Pet Clinic Tracker — Full-Stack Capstone System (WEBDEV2)

**Developer:** Jhelianne Figuerres  
**Stack:** Java 24/27, Spring Boot 4.0.0, Spring Security (Session + CSRF), Spring Data JPA / Hibernate, MySQL 8+, Vanilla JS / HTML / CSS

## 1. Key Features
* **Role-Based Access Control (RBAC) & CSRF Protection:**
  * `viewer` (`ViewerPass123!`) — Read-only access (`GET /api/pets`, `GET /api/owners`, `GET /api/vaccinations`).
  * `staff` (`StaffPass123!`) — Full CRUD + atomic vaccination workflows (`POST`, `PUT`, `DELETE` protected by `X-XSRF-TOKEN`).
* **Two-Resource CRUD & Validation:** Paginated/filtered pet management (`/api/pets`), owner directory (`/api/owners`), and centralized `@RestControllerAdvice` JSON error handling (`400`, `401`, `403`, `404`, `409`).
* **Atomic Vaccination Workflow (`@Transactional`):** Records vaccinations in `pet_vaccination` and updates pet status atomically, rolling back completely on failure.

## 2. Quick Start
```bash
# Run application
./mvnw spring-boot:run \
  -Dspring.datasource.url=jdbc:mysql://localhost:3306/petclinic_capstone?useSSL=false \
  -Dspring.datasource.username=petclinic_app \
  -Dspring.datasource.password=PetApp2026!Local

# Run automated integration tests (10/10 passing)
./mvnw test \
  -Dspring.datasource.url=jdbc:mysql://localhost:3306/petclinic_capstone?useSSL=false \
  -Dspring.datasource.username=petclinic_app \
  -Dspring.datasource.password=PetApp2026!Local