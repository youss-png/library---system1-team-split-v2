# Technical Documentation
## Library Management System

**Live Frontend (GitHub Pages):** https://youss-png.github.io/library---system1-team-split-v2/  
**Repository:** [youss-png/library---system1-team-split-v2](https://github.com/youss-png/library---system1-team-split-v2)

---

## 1. Architecture Overview

The application uses a layered client-server architecture with zero external Java dependencies and supports two runtime modes:

1. **Java 17 Backend Mode (Local or Cloud Docker/Render):**
   - `Main.java` wires repositories, services, admin bootstrap, and `ApiServer`.
   - `ApiServer` binds `/api` to `ApiHandler` and `/` to `StaticHandler` using `Executors.newFixedThreadPool(8)`.
   - Data is stored in TSV files (`books.tsv`, `members.tsv`, `loans.tsv`, `users.tsv`).
2. **GitHub Pages Browser Mode (`LocalAPI`):**
   - Static files in `/docs` are published by GitHub Pages.
   - When served from `*.github.io` without a configured remote API URL, `api.js` automatically delegates requests to `local-api.js` (`localStorage` + `sessionStorage` + Web Crypto PBKDF2).
   - Users can connect the GitHub Pages frontend to any live hosted Java backend via the `Connect Java server` toggle on `login.html` or by appending `?api=https://<backend-host>`.

> **Note:** `docs/` is a synced copy of `library---system1/fronted/` so GitHub Pages can serve the frontend directly from `/docs` on `main`. CI checks that both folders remain in sync.

---

## 2. Repository Structure

```text
.
├── .github/
│   ├── pull_request_template.md
│   └── workflows/build.yml        # Automated Java & Frontend CI pipeline
├── docs/                          # GitHub Pages published frontend (synced with fronted/)
├── documentation/                 # Project engineering documentation
│   ├── SRS.md                     # Software Requirements Specification
│   ├── TECHNICAL_DOCS.md          # This file
│   ├── UML_DIAGRAMS.md            # Use Case, Class, Sequence, Architecture, ER, State
│   └── SCRUM_NOTES.md             # Sprint & Milestone documentation
├── library---system1/
│   ├── Dockerfile                 # Multi-stage JDK 17 build / JRE 17 runtime image
│   ├── .dockerignore
│   ├── README.md                  # Java application setup guide
│   ├── TEAM_SPLIT.md              # Module ownership reference
│   ├── backend/src/
│   │   ├── Main.java              # Entry point & env configuration
│   │   ├── model/                 # Book, Member, Loan, User
│   │   ├── repository/            # BaseRepository + TSV entity repositories
│   │   ├── service/               # LibraryService, AuthService, ApiException
│   │   ├── server/                # ApiServer, ApiHandler, JsonViews, StaticHandler
│   │   ├── util/                  # Json, TsvFile
│   │   └── tests/                 # ServiceTests, AuthTests
│   ├── fronted/                   # Source HTML/CSS/JS frontend
│   └── scripts/
│       ├── setup-github.sh        # Initial GitHub issues/milestones helper
│       └── test-local-api.mjs     # Automated Node.js E2E test for LocalAPI
├── render.yaml                    # Render Blueprint for containerized Java backend
└── README.md                      # Top-level project overview
```

---

## 3. Backend Layers

| Package | Class | Responsibility |
|---|---|---|
| *(default)* | `Main` | Reads `PORT` and `LIBRARY_DATA_DIR`, initializes repositories, seeds sample data on first run, ensures the single admin exists, and starts `ApiServer`. |
| `model` | `Book` | Domain entity (`id`, `title`, `author`, `category`, `year`, `copies`). |
| `model` | `Member` | Domain entity (`id`, `name`, `email`, `phone`). |
| `model` | `Loan` | Domain entity (`id`, `bookId`, `memberId`, `loanDate`, `dueDate`, `returnDate`) plus `isReturned()`, `isOverdue()`, and `getStatus()`. |
| `model` | `User` | Domain entity (`id`, `username`, `passwordHash`, `role`, `memberId`) with `Role { ADMIN, USER }` and `isAdmin()`. |
| `repository` | `BaseRepository<T>` | Generic synchronized in-memory store backed by `TsvFile` (`load`, `findAll`, `findById`, `save`, `delete`, `nextId`, `fileExists`). |
| `repository` | `BookRepository`, `MemberRepository`, `LoanRepository`, `UserRepository` | TSV row serialization/deserialization; `UserRepository` adds case-insensitive `findByUsername`. |
| `service` | `LibraryService` | Business rules, input validation, CRUD for books/members/loans, borrowing/returning constraints, `availableCopies`, `stats()`, and `seedSampleData()`. |
| `service` | `AuthService` | Single admin bootstrap, registration (linked `Member` + `USER`), username/unique-email login, PBKDF2 hashing, in-memory sessions, password change, and cascading account deletion when a member is removed. |
| `service` | `ApiException` | Runtime exception carrying HTTP status (`400`, `401`, `403`, `404`). |
| `server` | `ApiServer` | Wraps `com.sun.net.httpserver.HttpServer`, attaches `/api` and `/` contexts, uses an 8-thread executor. |
| `server` | `ApiHandler` | CORS handling, form/query parsing, cookie & Bearer token auth, RBAC enforcement, routing, and JSON error mapping (`500` on unexpected errors). |
| `server` | `JsonViews` | Converts domain entities and dashboard maps into JSON objects/arrays (`book`, `books`, `member`, `members`, `loan`, `loans`, `user`, `stats`). |
| `server` | `StaticHandler` | Serves static assets with MIME types, `Cache-Control: no-cache`, and path-traversal protection. |
| `util` | `Json` | Minimal zero-dependency JSON escaping and formatting helpers. |
| `util` | `TsvFile` | UTF-8 TSV reader/writer with backslash escaping and atomic `.tmp` rename writes. |

---

## 4. Data Storage Schema (TSV)

All files are UTF-8 encoded, tab-delimited, without header rows, stored in `library---system1/backend/data/` (or `LIBRARY_DATA_DIR`). Escaped sequences: `\\`, `\t`, `\n`, `\r`.

### `books.tsv`
| Column | Field | Type | Notes |
|---|---|---|---|
| 0 | `id` | `int` | Auto-incremented primary key |
| 1 | `title` | `String` | Required |
| 2 | `author` | `String` | Required |
| 3 | `category` | `String` | Optional |
| 4 | `year` | `int` | `0` or `1000..currentYear+1` |
| 5 | `copies` | `int` | `1..999` |

### `members.tsv`
| Column | Field | Type | Notes |
|---|---|---|---|
| 0 | `id` | `int` | Auto-incremented primary key |
| 1 | `name` | `String` | Required |
| 2 | `email` | `String` | Optional; validated format when present |
| 3 | `phone` | `String` | Optional |

### `loans.tsv`
| Column | Field | Type | Notes |
|---|---|---|---|
| 0 | `id` | `int` | Auto-incremented primary key |
| 1 | `bookId` | `int` | FK → `books.tsv` |
| 2 | `memberId` | `int` | FK → `members.tsv` |
| 3 | `loanDate` | `LocalDate` | ISO-8601 (`YYYY-MM-DD`) |
| 4 | `dueDate` | `LocalDate` | ISO-8601 (`loanDate + days`, `1..60`) |
| 5 | `returnDate` | `LocalDate` | Empty string when unreturned |

### `users.tsv`
| Column | Field | Type | Notes |
|---|---|---|---|
| 0 | `id` | `int` | Auto-incremented primary key |
| 1 | `username` | `String` | Unique, `[A-Za-z0-9_]{3,20}` |
| 2 | `passwordHash` | `String` | `<base64(salt)>:<base64(hash)>` |
| 3 | `role` | `Role` | `ADMIN` or `USER` |
| 4 | `memberId` | `int` | `0` for `ADMIN`; FK → `members.tsv` for `USER` |

---

## 5. Security & Authentication Design

- **Password Hashing:** `PBKDF2WithHmacSHA256`, 16-byte `SecureRandom` salt, 120,000 iterations, 256-bit output (100,000 iterations in browser `LocalAPI` Web Crypto). Verification uses `MessageDigest.isEqual` for constant-time comparison.
- **Session Tokens:** 32 random bytes encoded as URL-safe Base64 without padding, stored in `ConcurrentHashMap<String, Integer>` (token → userId).
- **Transport:** Sent both as an `HttpOnly; SameSite=Lax` cookie (`session`) and in the login JSON body (`token`) for cross-origin `Authorization: Bearer <token>` usage.
- **CORS:** Controlled by `LIBRARY_ALLOWED_ORIGINS` (comma-separated origins, or `*`). When unset, defaults to `https://youss-png.github.io`, `http://localhost(:*)`, and `http://127.0.0.1(:*)`. Handles `OPTIONS` preflight with `204`.
- **RBAC:** Enforced server-side inside `ApiHandler.route()` and `ApiHandler.loans()`. Non-admin requests to admin routes return `HTTP 403`. Returning another member's loan returns `HTTP 403`.
- **Static File Safety:** `StaticHandler` normalizes paths and checks `file.startsWith(root)` before reading from disk.

---

## 6. REST API Reference

**Base Path:** `/api`  
**Request Encoding:** `application/x-www-form-urlencoded` (or URL query parameters)  
**Response Encoding:** `application/json; charset=UTF-8`  
**Error Format:** `{"error": "Human-readable message"}`

| Method | Endpoint | Auth | Parameters | Success Response (`200`) | Error Codes |
|---|---|---|---|---|---|
| `POST` | `/api/auth/register` | Public | `fullName`, `email`, `username`, `password` | `{"ok":true}` | `400` |
| `POST` | `/api/auth/login` | Public | `username` (or email), `password` | `{id, username, name, role, memberId, token}` + `Set-Cookie` | `401` |
| `POST` | `/api/auth/logout` | Any | — | `{"ok":true}` + clears cookie | — |
| `GET` | `/api/auth/me` | User/Admin | — | `{id, username, name, role, memberId}` | `401` |
| `POST` | `/api/auth/password` | User/Admin | `currentPassword`, `newPassword` | `{"ok":true}` | `400`, `401` |
| `GET` | `/api/stats` | Admin | — | `{titles, copies, available, members, activeLoans, returnedLoans, overdue}` | `401`, `403` |
| `GET` | `/api/books` | User/Admin | `q` (optional search query) | `[{id, title, author, category, year, copies, available}]` | `401` |
| `POST` | `/api/books` | Admin | `title`, `author`, `category`, `year`, `copies` | `{id, title, author, category, year, copies, available}` | `400`, `401`, `403` |
| `PUT` | `/api/books/{id}` | Admin | `title`, `author`, `category`, `year`, `copies` | `{id, title, author, category, year, copies, available}` | `400`, `401`, `403`, `404` |
| `DELETE` | `/api/books/{id}` | Admin | — | `{"ok":true}` | `400`, `401`, `403`, `404` |
| `GET` | `/api/members` | Admin | — | `[{id, name, email, phone, activeLoans}]` | `401`, `403` |
| `POST` | `/api/members` | Admin | `name`, `email`, `phone` | `{id, name, email, phone, activeLoans}` | `400`, `401`, `403` |
| `PUT` | `/api/members/{id}` | Admin | `name`, `email`, `phone` | `{id, name, email, phone, activeLoans}` | `400`, `401`, `403`, `404` |
| `DELETE` | `/api/members/{id}` | Admin | — | `{"ok":true}` (also removes linked user & sessions) | `400`, `401`, `403`, `404` |
| `GET` | `/api/loans` | User/Admin | — | `[{id, bookId, bookTitle, memberId, memberName, loanDate, dueDate, returnDate, status}]` (user sees own only) | `401` |
| `POST` | `/api/loans` | User/Admin | `bookId`, `memberId` (admin only), `days` (default `14`) | Loan JSON object | `400`, `401`, `404` |
| `POST` | `/api/loans/{id}/return` | Owner/Admin | — | Updated Loan JSON object (`status: "returned"`) | `400`, `401`, `403`, `404` |

---

## 7. Frontend Architecture

| File | Global | Role |
|---|---|---|
| `js/api.js` | `API` | Unified HTTP client (`get`, `post`, `put`, `del`, token helpers); auto-selects `LocalAPI` on static GitHub Pages when no server URL is configured. |
| `js/local-api.js` | `LocalAPI` | Browser-side mirror of the Java REST API using `localStorage`, `sessionStorage`, and Web Crypto PBKDF2. |
| `js/session.js` | `Session` | Holds current logged-in `user` and `isAdmin()`. |
| `js/ui.js` | `UI` | DOM helpers (`$`, `esc`), `toast`, `openForm`, `confirmDialog`, `empty`, and date formatters. |
| `js/app.js` | `VIEWS` | Hash-based router (`#dashboard`, `#books`, `#members`, `#loans`), role-based nav builder, change password modal, logout. |
| `js/login.js` | — | Sign-in, registration, and `Connect Java server` configuration UI. |
| `js/dashboard.js` | `DashboardView` | Admin overview stats cards and recent loans table. |
| `js/books.js` | `BookView` | Catalog search, category filter, borrow action, and admin book CRUD. |
| `js/members.js` | `MemberView` | Admin member list and CRUD forms. |
| `js/loans.js` | `LoanView` | Active/overdue/returned loan filters, borrow dialog, and return action. |

---

## 8. Environment Variables & Cloud Deployment

| Variable | Default | Purpose |
|---|---|---|
| `PORT` | `8080` | HTTP server port (`1..65535`). |
| `LIBRARY_DATA_DIR` | `<project>/backend/data` | Directory where `*.tsv` files are persisted. |
| `LIBRARY_ADMIN_PASSWORD` | `admin123` | Initial password used only when no admin exists yet. |
| `LIBRARY_ALLOWED_ORIGINS` | GitHub Pages + localhost | Comma-separated allowed CORS origins (or `*`). |

### Hosting Options (including GitHub Student Developer Pack)
1. **Render (`render.yaml`):** Ready-to-deploy Blueprint using `library---system1/Dockerfile`. Set `LIBRARY_ADMIN_PASSWORD` securely in the Render dashboard and attach persistent disk if long-term TSV persistence across restarts is needed.
2. **Azure / DigitalOcean (via GitHub Student Developer Pack):** Deploy the Docker container built from `library---system1/Dockerfile`:
   ```bash
   docker build -t library-system library---system1
   docker run -p 8080:8080 \
     -e LIBRARY_ADMIN_PASSWORD='change-me' \
     -e LIBRARY_ALLOWED_ORIGINS='https://youss-png.github.io' \
     -v library_data:/app/backend/data \
     library-system
   ```
3. **Connecting Frontend to Hosted Backend:** Open `https://youss-png.github.io/library---system1-team-split-v2/?api=https://<your-backend-url>` or enter the URL under **Connect Java server** on the login page.

---

## 9. Testing & CI Pipeline

- **Java Unit Tests (`library---system1/backend/src/tests/`):**
  - `ServiceTests`: Books, Members, Loans, Overdue detection, Search, Dashboard Stats, and TSV Persistence.
  - `AuthTests`: Registration, username/email login, password hashing, RBAC admin uniqueness, logout, password change, persistence, and cascading delete on member removal.
- **Frontend & `LocalAPI` E2E Test (`library---system1/scripts/test-local-api.mjs`):**
  - Runs under Node.js 22 with simulated `youss-png.github.io` storage and validates end-to-end authentication, books, members, loans, overdue/returned stats, and RBAC errors.
- **GitHub Actions (`.github/workflows/build.yml`):**
  - `build-and-test` job: compiles Java 17 backend, runs `ServiceTests` and `AuthTests`, starts the server, and executes HTTP smoke tests (`401`, login, `/api/stats`, register, user `403`).
  - `frontend-check` job: validates JS syntax (`node --check`), verifies `docs/` matches `library---system1/fronted/`, and runs `test-local-api.mjs`.
