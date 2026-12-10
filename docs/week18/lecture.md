# WEBDEV2 Week 18 — Architecture, Security, Transactions & Diagnosis

## 1. End-to-End Architecture & Request Trace
The Pet Clinic Tracker uses a layered full-stack architecture backed by MySQL:
1. **Frontend (`src/main/resources/static/`):** Vanilla HTML, CSS, and JavaScript send `fetch()` requests with credentials and `X-XSRF-TOKEN` (when mutating), handling loading, empty, success, and error UI states.
2. **Controller & DTO Boundary (`src/main/java/.../controller/`, `.../dto/`):** REST controllers receive validated request DTOs (`@Valid`), delegate business operations to service classes, and return response DTOs or structured JSON errors.
3. **Service Layer (`src/main/java/.../service/`):** Enforces domain rules, pagination/filtering parameters, role/ownership checks where applicable, and `@Transactional` boundaries.
4. **Repository / JPA & MySQL (`src/main/java/.../repository/`, `.../entity/`):** Spring Data JPA repositories execute parameterized queries against normalized MySQL (`InnoDB`) tables (`pet_owner`, `pet`, `vaccine`, `pet_vaccination`).

Centralized exception handling (`@RestControllerAdvice`) translates validation failures (`400`), missing entities (`404`), conflicts/duplicates (`409`), and unexpected errors into consistent JSON error payloads without leaking stack traces. *(See walkthrough timestamp `01:00`.)*

## 2. Security Rationale
* **Adaptive Password Hashing:** Stored user accounts use adaptive password hashing (`BCryptPasswordEncoder`) rather than plaintext or fast unsalted hashes.
* **Session Management & Logout:** Authenticated browser sessions are managed server-side with proper session invalidation on logout so subsequent requests using a logged-out session are rejected.
* **Backend-Enforced Roles & Ownership:** Authorization is enforced on backend endpoints/services (read-only role denied write operations with `403`, unauthenticated protected requests denied with `401`), not merely by hiding buttons in the frontend.
* **CSRF Protection:** Cookie-based CSRF protection (`CookieCsrfTokenRepository`) requires a valid CSRF token on state-changing requests (`POST`, `PUT`, `DELETE`) in session-based browser flows.
* **Restricted Database Identity:** The application connects to MySQL using a least-privilege application account (`petclinic_app`) scoped to required DML privileges rather than `root`. *(See walkthrough timestamp `03:30`.)*

## 3. Business Rules, Transaction Boundary & Concurrency
* **Atomic Multi-Record Workflow:** Recording a vaccination inserts a `pet_vaccination` record and updates the related `pet` record inside a single `@Transactional` service method.
* **Success vs. Failed Rollback:** When all validations and persistence steps succeed, both changes commit together. When a controlled failure occurs after the first write, the transaction rolls back so no partial rows remain in MySQL.
* **Concurrency Handling:** Database constraints (`UNIQUE` indexes, foreign keys) and transactional isolation/versioning protect against conflicting updates and duplicate records under concurrent requests. *(See walkthrough timestamp `04:45`.)*

## 4. Testing Limitations, Release Tradeoff & Root-Cause Diagnosis
* **Testing Limitations:** Integration and browser checks validate core workflows and security boundaries locally, but do not simulate high-volume production load or multi-node failover.
* **Release Tradeoff:** Using server-managed sessions with cookie CSRF protection fits browser-based workflows cleanly and securely for this capstone scope, trading stateless token-only simplicity for explicit CSRF token handling on state-changing calls.
* **Root-Cause Diagnosis:** During local startup rehearsal, Spring Boot failed during `EntityManagerFactory` / `JdbcEnvironment` initialization with `Access denied` / `ErrorCode: 1045` when connecting to MySQL because the database user credentials/host grants did not match the runtime datasource configuration. Resolving the MySQL user privileges/grants for `petclinic_app` on `localhost` and providing matching `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` environment variables restored database metadata inspection and clean application startup on port `8080`. *(See walkthrough timestamps `06:00` and `07:15`.)*