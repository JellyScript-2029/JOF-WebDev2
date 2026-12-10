# WEBDEV2 Week 17 (F5) — Release User Acceptance Testing (UAT)

| UAT ID | Scenario | Expected Result | Status |
| :--- | :--- | :--- | :--- |
| **UAT-17-01** | Anonymous Protection & Login | Signed-out `/api/pets` returns `401`; `viewer` and `staff` login issues `HttpOnly` session + rotates CSRF | Ready for Packaged JAR Verification |
| **UAT-17-02** | Authorized CRUD (`staff`) & Reload Persistence | Create/Update Owner & Pet persist in MySQL across page reload & JAR restart | Ready for Packaged JAR Verification |
| **UAT-17-03** | Read-Only Denial (`viewer`) | `viewer` `POST` and `PATCH` requests fail with `403 Forbidden` | Ready for Packaged JAR Verification |
| **UAT-17-04** | Report, Filter, Sort & Pagination | Species filter, sort, pagination, pet detail lookup, and `vw_pet_vaccination_report` work | Ready for Packaged JAR Verification |
| **UAT-17-05** | Atomic Vaccination & Forced Rollback | Commit persists both tables; `simulateFailureAfterFirstWrite: true` rolls back cleanly (`409`) | Ready for Packaged JAR Verification |
| **UAT-17-06** | Logout & Session Invalidation | `POST /api/auth/logout` clears session; subsequent `/api/pets` returns `401` | Ready for Packaged JAR Verification |
