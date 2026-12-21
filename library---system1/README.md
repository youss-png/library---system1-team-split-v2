# Library Management System (Application)

A library web application for managing books, members, and loans. The frontend is built with HTML, CSS, and JavaScript; the backend is a zero-dependency **Java 17** HTTP server storing data in atomic TSV files (no external database required).

## Live Deployment

- **GitHub Pages (Live Frontend):** https://youss-png.github.io/library---system1-team-split-v2/
  - Runs immediately in browser mode (`docs/js/local-api.js`, `localStorage` per browser, default admin: `admin` / `admin123`).
  - To connect the hosted frontend to a live shared Java backend, deploy this folder using [`Dockerfile`](./Dockerfile) or [`../render.yaml`](../render.yaml), then use **Connect Java server** on the login page or open the Pages URL with `?api=https://your-backend-url`.

For full engineering documentation (SRS, Technical Docs, UML Diagrams, Scrum Notes), see the [`../documentation/`](../documentation/) folder and the [root README](../README.md).

## Accounts and login

- **Admin:** one account is created automatically on the first run. Username: `admin`.
- Set `LIBRARY_ADMIN_PASSWORD` before the first run to choose a secure initial admin password. If it is not set, the development default is `admin123`; change it immediately after the first login.
- **Users:** anyone can create a regular account from the login page. Registration also creates the linked library member.
- Users can log in with either their **username** or a **unique linked member email** (case-insensitive).
- Passwords are stored as salted PBKDF2 hashes in `backend/data/users.tsv`, not as plain text. Sessions live in memory (Cookie + `Authorization: Bearer` token), so restarting the server signs everyone out while keeping account data.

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

### Optional Environment Variables

| Variable | Default | Purpose |
|---|---|---|
| `PORT` | `8080` | HTTP server port |
| `LIBRARY_DATA_DIR` | `backend/data` | Runtime TSV storage directory |
| `LIBRARY_ADMIN_PASSWORD` | `admin123` | Initial admin password (first run only) |
| `LIBRARY_ALLOWED_ORIGINS` | GitHub Pages + localhost | Comma-separated CORS allowed origins |

## Project structure

```text
library---system1/
  Dockerfile         Container build for hosted Java backend
  .dockerignore
  backend/src/       Java models, repositories, services, HTTP API and tests
  fronted/           HTML, CSS and JavaScript frontend (synced to ../docs/)
  scripts/           GitHub setup helper and LocalAPI E2E test script
```

Runtime data is written to `backend/data/*.tsv` and is intentionally excluded from Git.

## Tests

```bash
# Java unit tests
mkdir -p backend/out
javac -d backend/out $(find backend/src -name "*.java")
java -cp backend/out tests.ServiceTests
java -cp backend/out tests.AuthTests

# Frontend LocalAPI E2E test (Node.js 18+)
node scripts/test-local-api.mjs
```

## REST API

All endpoints except registration and login require a session (cookie or `Authorization: Bearer <token>`). Admin-only routes return HTTP `403` to regular users.

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/auth/register` | Create a regular account |
| POST | `/api/auth/login` | Sign in (username or unique email) |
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

The root workflow at [`.github/workflows/build.yml`](../.github/workflows/build.yml) compiles the Java backend, runs `ServiceTests` and `AuthTests`, runs HTTP smoke tests, checks frontend JavaScript syntax, verifies `docs/` matches `fronted/`, and executes `scripts/test-local-api.mjs`.
