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

## 6. Scrum Meeting Notes Template (Fill in by Team)

### Meeting Entry
- **Date:** YYYY-MM-DD
- **Sprint / Milestone:** Sprint X
- **Attendees:** `[Names]`
- **Progress since last meeting:**
  - Member: ...
- **Blockers:**
  - None / ...
- **Next actions & owners:**
  - Task — Owner — Target date
