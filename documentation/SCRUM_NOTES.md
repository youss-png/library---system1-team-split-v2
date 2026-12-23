# Scrum Notes, Sprint Summaries & Milestone Tracking
## Library Management System

This document tracks the project's Agile Milestones, Sprint summaries, backlog completion, and retrospective action items based strictly on the repository's GitHub Issues, Pull Requests, and commit history.

> **Note:** Exact in-person/voice meeting dates, attendance records, and sprint review sign-offs should be updated directly by the team members before the discussion slot.

---

## 1. Milestones Overview

| Milestone | Scope | Issues Closed | Issues Open | Status |
|---|---|---|---|---|
| **Frontend Phase 1** | Complete all frontend implementation tasks and prepare a working demo for Phase 1 evaluation | 6 (`#1`–`#6`) | 0 | All issues completed |
| **Phase 2 - Backend & Documentation** | Implement backend features, testing, documentation, UML diagrams, CI/CD pipeline, and deployment | 15 (`#18`–`#32`) | 0 | All issues completed |

**GitHub Backlog:** Tracked via GitHub Issues (`#1`–`#6`, `#18`–`#32`) and linked GitHub Projects boards.

---

## 2. Sprint 1 — Phase 1: Frontend Foundation
**Period:** November 29–30, 2026  
**Milestone:** `Frontend Phase 1`  
**Sprint Goal:** Build the complete HTML/CSS/JS frontend views, shared UI helpers, API helper, and GitHub Pages deployment baseline.

### Completed Backlog Items & Pull Requests
| Issue | Title | Assigned Member | Related PR | Merged |
|---|---|---|---|---|
| `#1` | `[Frontend] Implement Login and Register Pages` | `youss-png` | PR `#7` (`feature/login-register`) | Yes |
| `#2` | `[Frontend] Implement Books Management Page` | `mansournada090` | PR `#15` (`feature/books-page`) / PRs `#11`–`#14` | Yes |
| `#3` | `[Frontend] Implement Loans Management Page` | `youss-png` | PR `#8` (`feature/loans`) | Yes |
| `#4` | `[Frontend] Implement App Shell and API Helper` | `faresmohd80` | PR `#9` (`feature/frontend-app-shell-api`) | Yes |
| `#5` | `[Frontend] Implement Dashboard Page` | `hassangoda-rgb7` | PR `#10` (`feature/dashboard-page`) | Yes |
| `#6` | `[Frontend] Implement Global Styling and UI Helpers` | `beso131` | PR `#16` (`style/ui`), PR `#17` (`members`) | Yes |

### Sprint 1 Review Notes
- Delivered login/register UI, dashboard view, books management page, members page, loans page, shared `UI` helpers, `API` wrapper, and global CSS styling.
- Initial GitHub Pages deployment succeeded on November 30, 2026.

---

## 3. Sprint 2 — Phase 2: Java Backend Implementation
**Period:** December 12–20, 2026  
**Milestone:** `Phase 2 - Backend & Documentation`  
**Sprint Goal:** Implement the layered Java 17 HTTP backend, TSV persistence, PBKDF2 authentication, REST API endpoints, and initial unit tests.

### Completed Backlog Items & Pull Requests
| Issue(s) | Scope | Assigned Member | Related PR | Merged |
|---|---|---|---|---|
| `#18`, `#23`, `#24` | Authentication & User Management (Registration, Login, Logout, PBKDF2 hashing) | `faresmohd80` | PR `#34` (`feature/authentication`) | Yes |
| `#19`, `#25`, `#26` | Books Management (Model, Repository, Search & Availability) | `mansournada090` | PR `#35` (`feature/Book`) | Yes |
| `#20`, `#27`, `#28` | Members Management (Model, Repository, CRUD & View) | `beso131` | PR `#37` (`feature/member-management`) | Yes |
| `#21`, `#29`, `#30` | Loans Management (Model, Repository, Borrow, Return, Overdue & Tests) | `hassangoda-rgb7` | PR `#33` (`feature/loans-hassan`) | Yes |
| `#22`, `#31`, `#32` | Dashboard Statistics & Library Reports + API Exception Handling | `youss-png` | PR `#36` (`feature/dashboard-statistics`), PR `#38` (`feature/api-exception`) | Yes |

### Sprint 2 Review Notes
- Full Java 17 backend implemented with zero external dependencies and TSV atomic persistence.
- `AuthTests` and `ServiceTests` introduced and wired into GitHub Actions.

---

## 4. Sprint 3 — Stabilization, Deployment, Testing & Phase 2 Documentation
**Period:** December 20–21, 2026  
**Milestone:** `Phase 2 - Backend & Documentation`  
**Sprint Goal:** Stabilize CI and live deployment, fix frontend-backend integration issues, expand test coverage, and complete Phase 2 engineering documentation.

### Completed Pull Requests
| PR | Branch | Summary |
|---|---|---|
| PR `#39` | `fix/deployment-docs-and-ci` | Fixed Java CI discovery and updated deployment documentation |
| PR `#40` | `fix/dashboard-returned-loans` | Added `returnedLoans` statistic to dashboard API & UI |
| PR `#41` | `fix/github-pages-docs-source` | Restored GitHub Pages `/docs` build and published synced frontend files |
| PR `#42` | `fix/login-backend-connection` | Fixed login error on GitHub Pages via `LocalAPI`, added email login, CORS & Bearer token auth, `Dockerfile`, and `render.yaml`, and fixed dashboard stat highlight bug |
| Current PR | `docs/phase2-complete-docs-tests-ci` | Added `SRS.md`, `TECHNICAL_DOCS.md`, `UML_DIAGRAMS.md`, `SCRUM_NOTES.md`, unified READMEs, expanded backend & `LocalAPI` tests, and added frontend CI verification |

---

## 5. Team Retrospective & Open Action Items

### What Went Well
- Clean separation of concerns between Java layers (`model`, `repository`, `service`, `server`, `util`, `tests`) and frontend views (`dashboard`, `books`, `members`, `loans`).
- All PRs after Phase 1 setup follow dedicated feature/fix branches merged via Pull Requests into `main`.
- GitHub Actions CI passes automatically with compilation, unit tests, HTTP smoke tests, and frontend/E2E verification.
- Live frontend is accessible online via GitHub Pages (`https://youss-png.github.io/library---system1-team-split-v2/`).

### Action Items (Requires Team Action Before Discussion)
1. **Individual Git Contributions:** Ensure `beso131` and `mansournada090` submit their own commits and Pull Requests from their GitHub accounts (currently 0 commits/PRs appear under their usernames).
2. **Git Author Attribution:** Clarify/align local `git config user.name` & `user.email` for `Joe123-B` (`Youssef123@gmail.com`) vs `youss-png` and `ahmedalmaliky` (`ahmed@gmail.com`) vs `hassangoda-rgb7`.
3. **Live Shared Java Backend Hosting:** Deploy `library---system1/` using `render.yaml` / `library---system1/Dockerfile` (or a host from the GitHub Student Developer Pack such as Azure/DigitalOcean) if a live shared multi-user backend URL is required during evaluation, then connect it via `?api=<backend-url>`.
4. **Close Completed Milestones:** Close `Frontend Phase 1` and `Phase 2 - Backend & Documentation` on GitHub once documentation and final review are signed off, and optionally add due dates/labels for cleanliness.
5. **Discussion Prep:** Record final meeting notes/attendance below and ensure every member can explain and demo their assigned modules.

---


---

## 7. Team Contribution Summary (GitHub Issues & Branches)

Counts below are based on the repository's GitHub Issues and the branch names currently present on GitHub. Issue counts are based on issue assignees. Branch ownership is mapped from the feature/fix branch names and the corresponding task/PR history; `main` is excluded because it is the shared integration branch.

| Team Member | GitHub Username | Assigned Issues | Feature/Work Branches |
|---|---|---:|---:|
| Youssef Tarek (Team Lead) | `youss-png` | 5 | 10 |
| Nada Mansour | `mansournada090` | 4 | 2 |
| Hassan Goda | `hassangoda-rgb7` | 4 | 2 |
| Fares Mohamed | `faresmohd80` | 4 | 2 |
| beso131 | `beso131` | 4 | 4 |
| **Total** | | **21** | **20** |

### Issue Breakdown by Member

- **Youssef Tarek — 5 issues:** `#1`, `#3`, `#22`, `#31`, `#32` (login/register, loans frontend, dashboard statistics, reports).
- **Nada Mansour — 4 issues:** `#2`, `#19`, `#25`, `#26` (books page, book management, search and availability).
- **Hassan Goda — 4 issues:** `#5`, `#21`, `#29`, `#30` (dashboard frontend, borrowing, returning and overdue loans).
- **Fares Mohamed — 4 issues:** `#4`, `#18`, `#23`, `#24` (application shell/API helper and authentication).
- **beso131 — 4 issues:** `#6`, `#20`, `#27`, `#28` (global styling/UI helpers and member management).

### Branch Breakdown by Member

- **Youssef Tarek — 10 branches:** `docs/phase2-complete-docs-tests-ci`, `docs/uml-usecase-and-class-only`, `feature/api-exception`, `feature/dashboard-statistics`, `feature/loans`, `feature/login-register`, `fix/dashboard-returned-loans`, `fix/deployment-docs-and-ci`, `fix/github-pages-docs-source`, `fix/login-backend-connection`.
- **Nada Mansour — 2 branches:** `feature/Book`, `feature/books-page`.
- **Hassan Goda — 2 branches:** `feature/dashboard-page`, `feature/loans-hassan`.
- **Fares Mohamed — 2 branches:** `feature/authentication`, `feature/frontend-app-shell-api`.
- **beso131 — 4 branches:** `feature/global-styling-ui-helpers`, `feature/member-management`, `members`, `style/ui`.

> Branch attribution is an administrative mapping from branch names and task/PR history, not proof that every commit on a branch was authored by the assigned member. The shared `main` branch is not counted for any individual.

---

## 8. Scrum Meeting — December 1, 2026

- **Date:** Tuesday, December 1, 2026
- **Time:** 3:30 (as recorded by the team; AM/PM was not specified)
- **Project:** Library Management System
- **Attendees:** Youssef Tarek, Nada Mansour, Hassan Goda, Fares Mohamed, and beso131
- **Meeting goal:** Review the frontend progress, discuss the project structure, and assign backend responsibilities.

### Progress Reviewed

- Youssef Tarek: GitHub project setup, Login and Register pages, and Loans page.
- Nada Mansour: Books management page.
- Hassan Goda: Dashboard page.
- Fares Mohamed: Application shell and frontend API helper.
- beso131: Global CSS styling, reusable UI helpers, and Members page.

### Backend Responsibilities Agreed

- Youssef Tarek: Backend core, dashboard statistics and reports, and API error handling.
- Nada Mansour: Book model/repository, searching, and available-copy handling.
- Hassan Goda: Loan operations (borrow, return, overdue handling) and tests.
- Fares Mohamed: Registration, login, logout, and password hashing.
- beso131: Member model/repository and add, edit, and delete operations.

---

## 9. Problems, Resolutions & Retrospective

The following entries describe technical challenges evidenced by the repository's implementation and later fixes. They are written as project retrospective items; they should not be interpreted as a verbatim record of what each member said during the December 1 meeting.

| Member / Area | Problem or challenge | Resolution / How it was handled |
|---|---|---|
| **Youssef — Backend core, dashboard and delivery** | Dashboard statistics needed to distinguish active, returned and overdue loans. The returned-loan count was missing from the dashboard output, and the statistic-card highlight could point to the wrong card. | Added the returned-loan statistic and a service test, then corrected the dashboard highlight mapping. API exception handling was also centralized so invalid requests return consistent errors. |
| **Nada — Books** | Book operations needed consistent validation and availability handling so that search results and available-copy counts remained correct after book changes. | Kept book data operations in the model/repository/service layers, added validation and search/availability handling, and covered book operations with automated service tests. |
| **Hassan — Loans** | Borrowing and returning affect both loan records and available book copies. Incorrect handling could allow unavailable copies to be borrowed or leave overdue/returned states inconsistent. | Implemented loan rules for availability, due dates, return updates and overdue detection, and added service tests for borrowing, returning and overdue scenarios. |
| **Fares — Authentication** | Login and registration required secure password storage and consistent authentication between the browser frontend and Java backend. Cross-origin requests and authorization headers also needed to work when frontend and backend were hosted separately. | Used PBKDF2 password hashing, authentication tests, CORS/preflight support and Bearer-token authorization alongside cookie authentication; login error handling was improved for frontend deployment modes. |
| **beso131 — Members and UI** | Member data needed validation and consistent persistence. Deleting a member who still had an active loan could also leave related loan data inconsistent. | Added member validation and repository operations, and expanded service tests to cover member CRUD and the active-loan deletion case. Shared UI helpers and styling were used to keep forms and feedback consistent across pages. |

### Cross-Team / Integration Issues

1. **GitHub Actions workflow was not being discovered:** the Java workflow was nested under the application folder instead of the repository-root `.github/workflows` directory. It was moved to the root so GitHub Actions could run Java compilation, tests and the HTTP smoke test.
2. **GitHub Pages build could not find its configured source:** the workflow expected a root `docs/` directory, but it was missing. The frontend files were published/synchronized into `docs/` and the Pages source was restored.
3. **Frontend/backend connection failed in hosted mode:** GitHub Pages can serve static frontend files but cannot run the Java backend. A browser-side `LocalAPI` mode was added for standalone Pages use, while separate backend hosting was supported through a configurable API URL, CORS and Bearer-token authentication.
4. **Team contribution attribution needed clarification:** some pull requests were opened under the repository owner's GitHub account even when the issue was assigned to another teammate. The team should align Git author identity and use individual accounts/branches where possible so contribution history is easier to verify.

### Lessons Learned

- Create branches from the correct base and use a Pull Request to merge completed work into `main`.
- Keep frontend hosting and Java backend hosting responsibilities clear.
- Add tests for business rules and integration behavior, not only UI rendering.
- Put GitHub Actions workflows in the repository-root `.github/workflows` directory.
- Verify issue assignees, branch names, commit authors and PR ownership before final evaluation.

---

## 10. Follow-up Actions

| Action | Owner | Expected outcome |
|---|---|---|
| Verify branch and commit attribution for each member | All members | GitHub history clearly reflects individual work |
| Confirm the final issue/branch counts before submission | Team Lead | Scrum report matches the latest repository state |
| Demonstrate each assigned module and its tests | All members | Every member can explain their contribution |
| Confirm whether a separately hosted Java backend is required for evaluation | Team Lead | Deployment plan matches evaluation requirements |

