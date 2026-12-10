# WEBDEV2 Week 15 (F3) — Authentication and Authorization

## 1. Role Permission Matrix & Backend Enforcement Boundary

Application authorization is enforced inside Spring Security (`SecurityConfig.java`) and controller/service boundaries—never solely by hiding buttons in Vanilla JS:

| Endpoint / Action | Anonymous (Signed Out) | `viewer` (`ROLE_VIEWER`) | `staff` (`ROLE_STAFF`) |
| :--- | :--- | :--- | :--- |
| `GET /`, `/index.html`, `/app.js`, `/styles.css` | Allowed (`200`) | Allowed (`200`) | Allowed (`200`) |
| `GET /api/auth/csrf`, `POST /api/auth/login`, `GET /api/auth/me` | Allowed (`200` / `401` on `/me`) | Allowed (`200`) | Allowed (`200`) |
| `GET /api/pets/**`, `/api/owners/**`, `/api/vaccines/**`, `/api/vaccinations/**` | Denied (`401 Unauthorized`) | Allowed (`200 OK`) | Allowed (`200 OK`) |
| `POST /api/pets`, `PUT /api/pets/{id}`, `DELETE /api/pets/{id}` | Denied (`401` / `403` CSRF) | Denied (`403 Forbidden`) | Allowed (`201` / `200` / `204`) |
| `POST /api/owners`, `PUT /api/owners/{id}`, `DELETE /api/owners/{id}` | Denied (`401` / `403` CSRF) | Denied (`403 Forbidden`) | Allowed (`201` / `200` / `204`) |
| `POST /api/vaccinations` (Atomic vaccination workflow) | Denied (`401` / `403` CSRF) | Denied (`403 Forbidden`) | Allowed (`201 Created` / `409` rollback) |

---

## 2. Authentication vs. Authorization & Database Identity Separation

* **Authentication (Who you are):** Verified via `POST /api/auth/login` using Spring Security's `AuthenticationManager` and `BCryptPasswordEncoder`. Upon success, Spring Security stores the authenticated `SecurityContext` in a server-side `HttpSession` bound to an `HttpOnly` `JSESSIONID` cookie.
* **Authorization (What you may do):** Evaluated per HTTP request in `SecurityFilterChain`. `ROLE_VIEWER` is restricted to safe `GET` operations, while `ROLE_STAFF` is required for all `POST`, `PUT`, and `DELETE` mutations.
* **Database Identity (`petclinic_app`):** Regardless of whether `viewer` or `staff` is signed in, Spring Boot connects to MySQL as `'petclinic_app'@'localhost'` (which has `SELECT, INSERT, UPDATE, DELETE` on `petclinic_capstone.*` and zero DDL privileges). Application roles govern user permissions; MySQL grants restrict what the backend service itself can execute.

---

## 3. Password Storage, Session Lifecycle, CSRF, and Same-Origin Policy

* **Adaptive Password Hashing (`BCryptPasswordEncoder`):** Raw passwords are never stored in source code, DTOs, logs, or frontend storage. `UserDetailsService` encodes test-account passwords in memory with BCrypt (`$2a$10$...`), and `/api/auth/me` returns only `username` and `roles`.
* **Session & Cookie Security:** `server.servlet.session.cookie.http-only=true` prevents JavaScript (`document.cookie`) from reading `JSESSIONID`, and `same-site=lax` mitigates cross-site cookie transmission. `POST /api/auth/logout` invalidates the server `HttpSession` and clears `SecurityContextHolder`.
* **CSRF Protection (`CookieCsrfTokenRepository` + `CsrfTokenRequestAttributeHandler`):** Because browser sessions automatically attach `JSESSIONID` on same-origin requests, all state-changing endpoints (`POST`, `PUT`, `DELETE`) require a valid `X-XSRF-TOKEN` header. `app.js` fetches `/api/auth/csrf`, caches the token in memory, attaches it to every mutation `fetch`, and refreshes/rotates the token after login and logout.
* **CSRF vs. CORS Distinction:** Serving static HTML/CSS/JS under the same origin (`http://localhost:8080`) eliminates cross-origin preflight overhead and keeps cookies strictly `same-origin`. CORS governs which origins may read responses in a browser; CSRF tokens prove that a state-changing request originated from our own authenticated UI rather than a forged third-party form.

---

## 4. Annotated Security Configuration & Test Diagnosis (`401` vs. `403` vs. Missing CSRF)

* **Custom JSON Entry Points:** Default Spring Security redirects unauthenticated browser requests to `/login` (`302` HTML), which breaks `fetch(...).then(r => r.json())`. `SecurityConfig.java` registers a custom `authenticationEntryPoint` returning `401 Unauthorized` JSON and an `accessDeniedHandler` returning `403 Forbidden` JSON.
* **Diagnosing `403 Forbidden` Causes:** Both a missing/stale `X-XSRF-TOKEN` header and an authenticated `ROLE_VIEWER` attempting a `POST`/`DELETE` return `403 Forbidden`. When verifying role enforcement (Test ST-05), we first obtain a valid `JSESSIONID` and fresh `X-XSRF-TOKEN` for `viewer` so the `403` response is proven to come from `hasRole("STAFF")` rather than a missing CSRF token.