# Software Requirements Specification (SRS)
## Library Management System

**Version:** 1.0  
**Date:** December 21, 2026  
**Repository:** [youss-png/library---system1-team-split-v2](https://github.com/youss-png/library---system1-team-split-v2)  
**Live Preview (GitHub Pages):** https://youss-png.github.io/library---system1-team-split-v2/

---

## 1. Introduction

### 1.1 Purpose
This Software Requirements Specification (SRS) defines the functional, non-functional, interface, security, and data requirements for the **Library Management System**, a full-stack web application for managing books, library members, loans, user authentication, and administrative dashboard analytics.

### 1.2 Scope
The system enables:
- **Guests** to register a regular member account or sign in using their username or unique linked member email.
- **Regular Users (Members)** to browse and search the book catalog, borrow available books for themselves, view their own loans, return their own borrowed books, and change their password.
- **Administrators** to perform all user actions plus manage books (add, edit, delete), manage members (add, edit, delete), lend books to any member, view and return any loan, and monitor library statistics via a dashboard.

The project supports two runtime modes:
1. **Java 17 HTTP Server Mode:** Full multi-user backend with REST API (`/api/*`), static frontend hosting, session management, and persistent TSV file storage.
2. **GitHub Pages Browser Mode (`LocalAPI`):** Zero-backend static preview hosted on GitHub Pages that mirrors the REST API contract using browser `localStorage`/`sessionStorage` and Web Crypto PBKDF2 hashing (with optional connection to a live hosted Java server via `?api=<url>` or the login page toggle).

### 1.3 Definitions, Acronyms, and Abbreviations
| Term | Definition |
|---|---|
| **API** | Application Programming Interface (REST over HTTP, form-encoded input, JSON output). |
| **CORS** | Cross-Origin Resource Sharing, controlled via `LIBRARY_ALLOWED_ORIGINS`. |
| **CRUD** | Create, Read, Update, Delete. |
| **PBKDF2** | Password-Based Key Derivation Function 2 (`PBKDF2WithHmacSHA256`). |
| **RBAC** | Role-Based Access Control (`ADMIN` vs `USER`). |
| **TSV** | Tab-Separated Values plain-text persistence format. |
| **Loan Status** | `active` (unreturned, due date ≥ today), `overdue` (unreturned, due date < today), or `returned` (return date set). |

### 1.4 References
- [`documentation/TECHNICAL_DOCS.md`](./TECHNICAL_DOCS.md) — System architecture, storage schema, security, and API details.
- [`documentation/UML_DIAGRAMS.md`](./UML_DIAGRAMS.md) — Use Case, Class, Sequence, Architecture, ER, and State diagrams.
- [`documentation/SCRUM_NOTES.md`](./SCRUM_NOTES.md) — Sprint summaries and Milestone tracking.
- [`library---system1/README.md`](../library---system1/README.md) — Local setup and Java server instructions.

---

## 2. Overall Description

### 2.1 Product Perspective
The Library Management System is a standalone web application implemented without third-party Java dependencies. The backend uses JDK 17's built-in `com.sun.net.httpserver.HttpServer`, and the frontend is built with vanilla HTML5, CSS3, and ES6+ JavaScript.

### 2.2 User Classes and Characteristics
| Role | Description | Access Scope |
|---|---|---|
| **Guest** | Unauthenticated visitor | Can access login/registration page, register a `USER` account, and log in. |
| **Regular User (`USER`)** | Registered library member linked to exactly one `Member` record (`memberId > 0`). | Search/view books, borrow books for self, view/return own loans, change own password, log out. |
| **Administrator (`ADMIN`)** | Single system-created admin account (`username: admin`, `memberId: 0`). | Full access to dashboard statistics, books CRUD, members CRUD, all loans (borrow/return for any member), password change, log out. |

### 2.3 Operating Environment
- **Server Runtime:** Java Development Kit (JDK) 17 or newer (Linux, macOS, Windows, or Docker `eclipse-temurin:17-jre`).
- **Client Runtime:** Any modern desktop or mobile browser supporting Fetch API, ES6+, `localStorage`, and (for Pages mode) Web Crypto API (`crypto.subtle`).
- **Hosting:** Static frontend on GitHub Pages (`/docs`); containerized Java backend ready for Docker / Render (`render.yaml`, `Dockerfile`).

### 2.4 Design and Implementation Constraints
- No external database server is used; persistence relies on atomic TSV writes under `backend/data/` (configurable via `LIBRARY_DATA_DIR`).
- Only one `ADMIN` account may exist and cannot be created via public registration.
- Sessions are stored in server memory (`ConcurrentHashMap`); restarting the Java server logs all active users out while preserving persisted data files.
- Request bodies are sent as `application/x-www-form-urlencoded` (or query parameters); responses are UTF-8 JSON.

### 2.5 Assumptions and Dependencies
- First server startup seeds 6 sample books and 2 sample members if none of `books.tsv`, `members.tsv`, or `loans.tsv` exists.
- The initial admin password defaults to `admin123` unless `LIBRARY_ADMIN_PASSWORD` is configured prior to first run.
- Browser `LocalAPI` mode stores data locally per browser and is intended as an accessible preview until connected to a shared hosted Java backend.

---

## 3. Functional Requirements

### 3.1 Authentication & Account Management
| ID | Requirement | Actor | Priority | Endpoint / Component |
|---|---|---|---|---|
| **FR-01** | The system shall create exactly one `ADMIN` account on first startup using `LIBRARY_ADMIN_PASSWORD` (or default `admin123`). | System | High | `AuthService.ensureAdmin` |
| **FR-02** | The system shall allow guests to register a new `USER` account with full name, optional email, username, and password, automatically creating a linked `Member` record. | Guest | High | `POST /api/auth/register` |
| **FR-03** | The system shall allow users and the admin to log in with either their username (case-insensitive) or a unique linked member email (case-insensitive) and password. | Guest | High | `POST /api/auth/login` |
| **FR-04** | Upon login, the system shall return the user profile and session token, and set an `HttpOnly; SameSite=Lax` session cookie. | Guest | High | `POST /api/auth/login` |
| **FR-05** | The system shall accept authentication tokens from either the `Authorization: Bearer <token>` header or the `session` cookie. | User, Admin | High | `ApiHandler.readToken` |
| **FR-06** | The system shall allow authenticated users to retrieve their current profile and role. | User, Admin | High | `GET /api/auth/me` |
| **FR-07** | The system shall allow authenticated users to log out, invalidating the session token and clearing the session cookie. | User, Admin | High | `POST /api/auth/logout` |
| **FR-08** | The system shall allow authenticated users to change their password after verifying their current password. | User, Admin | Medium | `POST /api/auth/password` |

### 3.2 Book Management
| ID | Requirement | Actor | Priority | Endpoint / Component |
|---|---|---|---|---|
| **FR-09** | Authenticated users shall be able to list all books and search by title, author, or category (case-insensitive), sorted alphabetically by title, showing total and available copies. | User, Admin | High | `GET /api/books?q=...` |
| **FR-10** | Administrators shall be able to add new books with title, author, category, publication year, and copy count. | Admin | High | `POST /api/books` |
| **FR-11** | Administrators shall be able to update existing book metadata and copy counts. | Admin | High | `PUT /api/books/{id}` |
| **FR-12** | Administrators shall be able to delete books that have no active (unreturned) loans. | Admin | High | `DELETE /api/books/{id}` |

### 3.3 Member Management
| ID | Requirement | Actor | Priority | Endpoint / Component |
|---|---|---|---|---|
| **FR-13** | Administrators shall be able to list all library members sorted alphabetically by name, including each member's active loan count. | Admin | High | `GET /api/members` |
| **FR-14** | Administrators shall be able to add a new member with name, optional email, and optional phone. | Admin | High | `POST /api/members` |
| **FR-15** | Administrators shall be able to update an existing member's name, email, and phone. | Admin | Medium | `PUT /api/members/{id}` |
| **FR-16** | Administrators shall be able to delete a member who has no active loans; deleting the member shall also delete the linked `USER` account and invalidate its active sessions. | Admin | High | `DELETE /api/members/{id}` |

### 3.4 Loan Management
| ID | Requirement | Actor | Priority | Endpoint / Component |
|---|---|---|---|---|
| **FR-17** | Administrators shall be able to view all loans (newest first); regular users shall only see loans belonging to their linked `memberId`. | User, Admin | High | `GET /api/loans` |
| **FR-18** | Users shall be able to borrow an available book for themselves; administrators shall be able to borrow on behalf of any member, specifying a loan period (default 14 days). | User, Admin | High | `POST /api/loans` |
| **FR-19** | Users shall be able to return their own active/overdue loans; administrators shall be able to return any unreturned loan. | User, Admin | High | `POST /api/loans/{id}/return` |
| **FR-20** | Each loan shall compute its status dynamically as `active`, `overdue`, or `returned`. | System | High | `Loan.getStatus` |

### 3.5 Dashboard & Reporting
| ID | Requirement | Actor | Priority | Endpoint / Component |
|---|---|---|---|---|
| **FR-21** | Administrators shall be able to view real-time library statistics: `titles`, `copies`, `available`, `members`, `activeLoans`, `returnedLoans`, and `overdue`. | Admin | High | `GET /api/stats` |

### 3.6 Frontend & Hosted Mode Support
| ID | Requirement | Actor | Priority | Component |
|---|---|---|---|---|
| **FR-22** | The login page shall support connecting to a custom hosted Java backend URL via the UI toggle or `?api=https://...` query parameter, and gracefully operate in `LocalAPI` mode on static GitHub Pages. | Guest | Medium | `api.js`, `local-api.js`, `login.js` |

---

## 4. Business Rules & Validation

| ID | Rule | Error Status |
|---|---|---|
| **BR-01** | Username must match `[A-Za-z0-9_]{3,20}` and be unique (case-insensitive). | HTTP 400 |
| **BR-02** | Password must be at least 6 characters long. | HTTP 400 |
| **BR-03** | Email login is only permitted when the email uniquely matches a single non-admin member account; ambiguous emails are rejected. | HTTP 401 |
| **BR-04** | Book title and author are required; year must be `0` or between `1000` and `currentYear + 1`; copies must be between `1` and `999`. | HTTP 400 |
| **BR-05** | A book's copy count cannot be reduced below the number of copies currently borrowed, and a book with active loans cannot be deleted. | HTTP 400 |
| **BR-06** | Member name is required; if email is provided, it must match `^[^@\s]+@[^@\s]+\.[^@\s]+$`. Members with active loans cannot be deleted. | HTTP 400 |
| **BR-07** | Loan period must be between `1` and `60` days inclusive. | HTTP 400 |
| **BR-08** | A member cannot have more than **5** active loans simultaneously (`MAX_ACTIVE_LOANS_PER_MEMBER = 5`). | HTTP 400 |
| **BR-09** | A book cannot be borrowed when `availableCopies <= 0`, and a loan cannot be returned more than once. | HTTP 400 |

---

## 5. Non-Functional Requirements

| ID | Category | Requirement |
|---|---|---|
| **NFR-01** | **Security** | Passwords shall never be stored in plaintext. The Java backend uses per-user 16-byte random salt + `PBKDF2WithHmacSHA256` (120,000 iterations, 256-bit key) and constant-time comparison (`MessageDigest.isEqual`). |
| **NFR-02** | **Authorization** | All `/api/*` routes except login/register require a valid session (`HTTP 401`). Admin-only routes reject `USER` accounts with `HTTP 403`. Static serving prevents path traversal outside the frontend root directory. |
| **NFR-03** | **Reliability & Integrity** | TSV writes write to a sibling `.tmp` file and atomically replace the target file (`StandardCopyOption.REPLACE_EXISTING`) to prevent half-written files on crash. |
| **NFR-04** | **Concurrency** | Service and repository methods are `synchronized`, sessions use `ConcurrentHashMap`, and the HTTP server uses a fixed thread pool of 8 worker threads. |
| **NFR-05** | **Maintainability** | Backend follows a clean layered architecture (`model`, `repository`, `service`, `server`, `util`, `tests`) with zero external Java dependencies. |
| **NFR-06** | **Portability** | Backend runs on any OS with JDK 17+ or via Docker (`eclipse-temurin:17-jre`), configurable via environment variables (`PORT`, `LIBRARY_DATA_DIR`, `LIBRARY_ALLOWED_ORIGINS`, `LIBRARY_ADMIN_PASSWORD`). |
| **NFR-07** | **Usability** | Responsive web interface with hash-based navigation, search filtering, modal forms, toast notifications, confirmation dialogs, and clear error messages. |
| **NFR-08** | **Testability & CI** | Automated GitHub Actions workflow verifies compilation, unit tests (`ServiceTests`, `AuthTests`), live HTTP smoke tests, JavaScript syntax, and `LocalAPI` end-to-end behavior on push and pull requests. |

---

## 6. External Interface Requirements

### 6.1 User Interface
- **`login.html`:** Login and Registration tabs, username-or-email login field, optional `Connect Java server` configuration panel.
- **`index.html`:** App shell with sidebar navigation adapted by role (`Admin`: Dashboard, Books, Members, Loans; `Member`: Books, My Loans), change password modal, logout action, and dynamic content views (`dashboard.js`, `books.js`, `members.js`, `loans.js`).

### 6.2 Software / HTTP API Interface
All endpoints are mounted under `/api` and return `application/json; charset=UTF-8`. See [`TECHNICAL_DOCS.md`](./TECHNICAL_DOCS.md#6-rest-api-reference) for complete request/response schemas and status codes.

### 6.3 Storage Interface
Data is persisted as UTF-8 tab-separated files with backslash escaping (`\\`, `\t`, `\n`, `\r`):
- `books.tsv`
- `members.tsv`
- `loans.tsv`
- `users.tsv`

---

## 7. Requirements Traceability Matrix (Summary)

| Feature Area | Requirements | Backend Class(es) | Frontend File(s) | Test Coverage |
|---|---|---|---|---|
| Authentication | FR-01–FR-08, BR-01–BR-03 | `AuthService`, `User`, `UserRepository`, `ApiHandler` | `login.html`, `login.js`, `session.js`, `app.js` | `AuthTests.java`, CI smoke test |
| Books | FR-09–FR-12, BR-04–BR-05 | `Book`, `BookRepository`, `LibraryService`, `JsonViews` | `books.js` | `ServiceTests.java` |
| Members | FR-13–FR-16, BR-06 | `Member`, `MemberRepository`, `LibraryService`, `AuthService` | `members.js` | `ServiceTests.java`, `AuthTests.java` |
| Loans | FR-17–FR-20, BR-07–BR-09 | `Loan`, `LoanRepository`, `LibraryService`, `ApiHandler` | `loans.js` | `ServiceTests.java` |
| Dashboard | FR-21 | `LibraryService.stats`, `JsonViews.stats` | `dashboard.js` | `ServiceTests.java`, CI smoke test |
| Static / Hosted Mode | FR-22 | `StaticHandler`, `ApiHandler` (CORS/Bearer) | `api.js`, `local-api.js` | `test-local-api.mjs` |
