# Library Management System

A small library app for managing books, members and loans. The frontend is HTML, CSS and JavaScript; the backend is a Java 17 HTTP server. The backend currently stores data in TSV files (it does not use a database).

## Important: where this application runs

**GitHub Pages only hosts static files. It does not run this Java backend.** The full application (login, books, members, loans and dashboard) must be run with the Java server, either locally or on a Java-capable hosting service.

The live Pages site, when enabled, is only a static preview. It is not the working authenticated application.

## Accounts and login

- **Admin:** one account is created automatically on the first run. Username: `admin`.
- Set `LIBRARY_ADMIN_PASSWORD` before the first run to choose a secure initial admin password. If it is not set, the development default is `admin123`; change it immediately after the first login.
- **Users:** anyone can create a regular account from the login page. Registration also creates the linked library member.
- Passwords are stored as salted PBKDF2 hashes in `backend/data/users.tsv`, not as plain text. Sessions are held in memory, so restarting the server signs everyone out while keeping account data.

| Capability | Admin | Regular user |
|---|---|---|
| Dashboard and members | Yes | No |
| Add, edit and delete books | Yes | No |
| Browse and search books | Yes | Yes |
| Borrow books | For any member | For themselves |
| View loans | All loans | Their own loans |
| Return books | Any loan | Their own loans |

## Run locally

Requirements: JDK 17 or newer.

1. Open the `library---system1` directory in IntelliJ IDEA.
2. Run `backend/src/Main.java`.
3. Open [http://localhost:8080](http://localhost:8080).

Or run from the repository root:

```bash
cd library---system1
mkdir -p backend/out
javac -d backend/out $(find backend/src -name "*.java")
java -cp backend/out Main
```

To choose the first admin password on macOS/Linux:

```bash
LIBRARY_ADMIN_PASSWORD='use-a-long-unique-password' java -cp backend/out Main
```

On Windows PowerShell:

```powershell
$env:LIBRARY_ADMIN_PASSWORD = "use-a-long-unique-password"
java -cp backend/out Main
```

The server uses port `8080`. Make sure that port is free before starting it.

## Project structure

```text
library---system1/
  backend/src/       Java models, repositories, services, HTTP API and tests
  fronted/           HTML, CSS and JavaScript frontend
  scripts/           GitHub setup helper
  .github/workflows/ CI workflow
```

Runtime data is written to `backend/data/*.tsv` and is intentionally excluded from Git.

## Features

- Books: add, edit, delete, search by title, author or category, and view availability.
- Members: add, edit, delete and view active-loan counts.
- Loans: lend and return books; filter active, overdue and returned loans.
- Dashboard: book, copy, member and loan statistics.

## REST API

All endpoints except registration and login require a session. Admin-only routes return HTTP 403 to regular users.

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/auth/register` | Create a regular account |
| POST | `/api/auth/login` | Sign in |
| POST | `/api/auth/logout` | Sign out |
| GET | `/api/auth/me` | Current user |
| POST | `/api/auth/password` | Change password |
| GET | `/api/stats` | Dashboard statistics (admin) |
| GET / POST | `/api/books` | List/search books / add book (admin for writes) |
| PUT / DELETE | `/api/books/{id}` | Update / delete book (admin) |
| GET / POST | `/api/members` | List / add members (admin) |
| PUT / DELETE | `/api/members/{id}` | Update / delete member (admin) |
| GET / POST | `/api/loans` | List / borrow loans |
| POST | `/api/loans/{id}/return` | Return a loan |

## GitHub Actions

The Build and Test workflow compiles the Java backend, runs `ServiceTests` and `AuthTests`, then starts the server and checks the login page, authenticated routes and user/admin permissions.

This workflow is a CI check. It does not deploy or run the Java server on GitHub Pages.
