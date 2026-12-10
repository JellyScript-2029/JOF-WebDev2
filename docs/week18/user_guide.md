# WEBDEV2 Week 18 — End-User Guide

## 1. Roles & Signing In
Open `http://localhost:8080/` in a web browser.
* **Anonymous (Signed Out):** Protected clinic data is hidden and API endpoints return `401 Unauthorized`.
* **`viewer` (Read-Only):** Can inspect Pets, inspect single-pet details, filter by species, sort/paginate, view Pet Owners, view Recorded Vaccinations, and view the Joined Vaccination Summary Report. Write forms and Edit/Delete controls are hidden in the UI and blocked (`403 Forbidden`) at the backend.
* **`staff` (Clinic Manager):** Has full access to create, edit, and delete Pets and Owners, and to record atomic Vaccinations.

Click **Sign Out** when finished to invalidate your server session and clear the workspace.

## 2. Managing Pets & Pet Owners
* **Filter, Sort & Paginate:** Use the **All Species** dropdown and **Sort** selector to query `/api/pets`. Use **Previous** and **Next** to page through results (`5` pets per page).
* **Inspect Details:** Click **View** on any pet row or enter an ID in **Pet Detail Lookup** (`GET /api/pets/{id}`). Missing IDs display a clear `404` status message.
* **Create / Edit:** Fill in required fields (`*`) and click **Save Pet** or **Save Owner**. Invalid inputs preserve your entered values and display field-level validation messages so you can correct them. Clicking **Clear / Cancel** resets the form without submitting.
* **Delete Policy:** Deleting a record requires confirmation.
  * Deleting an **Owner** who still owns pets is rejected (`409 Conflict`) to preserve pet records.
  * Deleting a **Pet** that already has recorded vaccinations is rejected (`409 Conflict`) to preserve medical history.

## 3. Atomic Vaccination Workflow & Summary Report
1. Under **3. Atomic Clinic Workflow**, select a Pet, Vaccine, Administered Date, and optional Next Due Date.
2. Click **Record Vaccination** to insert the vaccination and mark the pet `[Vaccinated]` in one atomic database transaction.
3. Check **Simulate post-write failure** before submitting to test rollback behavior: the server executes the first insert, throws a controlled `409` error before commit, and rolls back both writes so the database and **Joined Vaccination Summary Report** remain unchanged.
