# WEBDEV2 Week 15 (F3) — Checkpoint & Controlled Access Evidence

## 1. Branch, Stack & Cross-Repository Links
* **Repository & Branch:** `https://github.com/JhelianneFiguerres/JOF-WebDev2/tree/week15`
* **Linked INFOMAN1 Folder:** `https://github.com/JhelianneFiguerres/JOF-InfoMan1/tree/main/week15`
* **Runtime Stack:** Java 27, Spring Boot 4.0.0, Spring Security 7, Spring Data JPA / Hibernate 7.1.8, MySQL 26.7.0, Vanilla HTML/CSS/JS (same-origin static resources).

---

## 2. Local Environment & Provisioning Setup (No Hardcoded Secrets)

1. **Database User Provisioning (Admin Connection):**
   Execute the sanitized template `JOF-InfoMan1/week15/access_control.sql` locally after substituting `<LOCAL_APP_PASSWORD>` so `'petclinic_app'@'localhost'` has `SELECT, INSERT, UPDATE, DELETE` on `petclinic_capstone.*` (zero DDL privileges).
2. **Environment Variables (Set in Local Shell Only):**
   ```powershell
   $env:DB_USERNAME="petclinic_app"
   $env:DB_PASSWORD="<YOUR_LOCAL_APP_PASSWORD>"
   $env:APP_VIEWER_PASSWORD="<YOUR_LOCAL_VIEWER_PASSWORD>"
   $env:APP_STAFF_PASSWORD="<YOUR_LOCAL_STAFF_PASSWORD>"