# WEBDEV2 Week 18 — Release-Readiness Audit (Ongoing Assessment 6)

> Note: This document records administrative release readiness for Ongoing Assessment 6 and is separate from Final Exam rubric scoring.

## 1. Source Location & Repository Check
* **Repository:** `https://github.com/JellyScript-2029/JOF-WebDev2`
* **Branch:** `finals` (`https://github.com/JellyScript-2029/JOF-WebDev2/tree/finals`)
* **Historical Branches Preserved:** `week13` through `week17` remain intact without history rewrites.
* **Required Deliverables Present on `finals`:**
  * `docs/week18/submission.md`
  * `docs/week18/setup.md`
  * `docs/week18/api_guide.md`
  * `docs/week18/user_guide.md`
  * `docs/week18/lecture.md`
  * `docs/week18/test_matrix.md`
  * `docs/week18/test_report.md`
  * `docs/week18/defects.md`
  * `docs/week18/readiness.md`
  * `docs/week18/evidence/`
  * `README.md`, `pom.xml`, `mvnw`, `mvnw.cmd`, `src/main/java`, `src/main/resources`, `src/test/java`

## 2. Requirement-to-Document & Video Timestamp Map
| Final Requirement | Document Reference | Video Timestamp |
| :--- | :--- | :--- |
| Project & release identity | `docs/week18/submission.md`, `README.md` | `00:00` |
| Architecture, DTOs, validation & errors | `docs/week18/lecture.md`, `docs/week18/api_guide.md` | `01:00` |
| Authenticated browser workflow & UI states | `docs/week18/user_guide.md`, `docs/week18/test_matrix.md` | `02:15` |
| Negative cases, auth/RBAC, CSRF & API checks | `docs/week18/lecture.md`, `docs/week18/test_matrix.md` | `03:30` |
| Atomic workflow, rollback & concurrency | `docs/week18/lecture.md`, `docs/week18/test_report.md` | `04:45` |
| Tests, fixed defects, startup & env var names | `docs/week18/defects.md`, `docs/week18/setup.md`, `docs/week18/test_report.md` | `06:00` |
| Individual defense & known limitations | `docs/week18/submission.md`, `docs/week18/lecture.md` | `07:15` |

## 3. Ownership, Security & Video Playback Check
* **Contributor Declaration:** Jhelianne Figuerres — full ownership of code, documentation, verification, and known limitations stated in `docs/week18/submission.md` and `docs/week18/lecture.md`.
* **Credential & Secret Check:** Verified no passwords, session cookies, tokens, or personal data appear in source files, `README.md`, `application.properties`, or `docs/`.
* **Unlisted Video Check:** Pending final recording against the fixed `finals` build; upload as **Unlisted**, replace `<YOUTUBE_UNLISTED_URL>` in `docs/week18/submission.md`, and verify playback in a signed-out/incognito browser window before submitting.
