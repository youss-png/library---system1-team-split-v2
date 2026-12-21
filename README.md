# Library Management System

A full-stack web application for managing **books**, **members**, **loans**, **authentication**, and **dashboard statistics**. Built with a zero-dependency **Java 17** HTTP server backend (`library---system1/`) and a responsive **HTML / CSS / JavaScript** frontend.

## Live Deployed Application

- **Live App (GitHub Pages):** https://youss-png.github.io/library---system1-team-split-v2/
- **Default Demo Admin (Browser Mode & Local First Run):** `admin` / `admin123` *(change after first login)*
- **Dual Mode Support:**
  1. **GitHub Pages (works immediately):** Automatically runs in browser mode using [`docs/js/local-api.js`](./docs/js/local-api.js) (`localStorage` + Web Crypto PBKDF2 per browser). Sign in, registration, books, members, loans, and dashboard stats all work out of the box.
  2. **Shared Hosted Java Backend:** Deploy `library---system1/` using [`library---system1/Dockerfile`](./library---system1/Dockerfile) or [`render.yaml`](./render.yaml) (supports `PORT`, `LIBRARY_DATA_DIR`, `LIBRARY_ADMIN_PASSWORD`, and `LIBRARY_ALLOWED_ORIGINS`), then connect it via **Connect Java server** on the login page or open the Pages URL with `?api=https://your-backend-url`.

> **Note for GitHub Student Developer Pack:** The frontend is live on GitHub Pages. For a shared multi-user Java backend, deploy the provided Docker image on Render (`render.yaml`) or any cloud provider included in the GitHub Student Developer Pack (such as Azure or DigitalOcean).

---

## Key Features

- **Authentication & RBAC:** Single auto-created `ADMIN` account, public `USER` registration (linked to a `Member`), login by username or unique member email, salted PBKDF2 password hashing, Cookie + Bearer token auth, password change, and logout.
- **Books Management:** Browse/search by title, author, or category (all users), view live copy availability, and add/edit/delete books (admin).
- **Members Management:** Add, edit, delete members and view active-loan counts (admin). Deleting a member cascades to remove their login account and sessions.
- **Loans Management:** Borrow books (up to 5 active loans per member, 1–60 day period), return books, and filter `active`, `overdue`, and `returned` loans (users manage their own; admins manage all).
- **Dashboard Analytics:** Admin summary showing titles, total copies, available copies, members, active loans, returned loans, and overdue loans.

---

## Local Setup & Run Instructions

**Requirements:** JDK 17 or newer.

### Option 1: Terminal
```bash
git clone https://github.com/youss-png/library---system1-team-split-v2.git
cd library---system1-team-split-v2/library---system1
mkdir -p backend/out
javac -d backend/out $(find backend/src -name "*.java")
java -cp backend/out Main
```
Open **http://localhost:8080** in your browser.

To set a custom initial admin password on first run:
- **macOS / Linux:** `LIBRARY_ADMIN_PASSWORD='your-strong-password' java -cp backend/out Main`
- **Windows PowerShell:** `$env:LIBRARY_ADMIN_PASSWORD = "your-strong-password"; java -cp backend/out Main`

### Option 2: IntelliJ IDEA
1. Open the `library---system1/` directory in IntelliJ IDEA.
2. Run `backend/src/Main.java`.
3. Open **http://localhost:8080**.

### Option 3: Docker
```bash
docker build -t library-system library---system1
docker run -p 8080:8080 -e LIBRARY_ADMIN_PASSWORD='your-strong-password' library-system
```

---

## Running Tests Locally

### Java Unit Tests
```bash
cd library---system1
javac -d backend/out $(find backend/src -name "*.java")
java -cp backend/out tests.ServiceTests
java -cp backend/out tests.AuthTests
```

### Frontend & `LocalAPI` End-to-End Test (Node.js 18+)
```bash
node library---system1/scripts/test-local-api.mjs
```

---

## Documentation & System Design

| Document | Contents |
|---|---|
| [`documentation/SRS.md`](./documentation/SRS.md) | Exhaustive Software Requirements Specification (FR, BR, NFR, Traceability) |
| [`documentation/TECHNICAL_DOCS.md`](./documentation/TECHNICAL_DOCS.md) | Architecture, TSV schema, security model, REST API reference, deployment |
| [`documentation/UML_DIAGRAMS.md`](./documentation/UML_DIAGRAMS.md) | Use Case, Sequence (Login/Borrow/Return), Class, ER, Architecture, State diagrams (Mermaid) |
| [`documentation/SCRUM_NOTES.md`](./documentation/SCRUM_NOTES.md) | Milestones, Sprint summaries, backlog mapping, retrospective & action items |
| [`library---system1/README.md`](./library---system1/README.md) | Application-specific setup and REST API summary |
| [`library---system1/TEAM_SPLIT.md`](./library---system1/TEAM_SPLIT.md) | Module ownership and team responsibilities |

---

## Automated CI/CD (GitHub Actions)

- **[`.github/workflows/build.yml`](./.github/workflows/build.yml):**
  - `build-and-test`: Compiles the Java 17 backend, runs `ServiceTests` and `AuthTests`, boots the server, and executes HTTP smoke tests (`401`, login, `/api/stats`, register, user `403`).
  - `frontend-check`: Validates JavaScript syntax (`node --check`), verifies `docs/` matches `library---system1/fronted/`, and runs `test-local-api.mjs`.
- **GitHub Pages (`pages-build-deployment`):** Automatically deploys `/docs` on every push to `main`.

---

## Team Members

| Member | GitHub Handle | Primary Assigned Area |
|---|---|---|
| Member 1 (Team Lead) | `youss-png` | GitHub setup, backend core, login UI, dashboard stats/reports, CI/deployment |
| Member 2 | `mansournada090` | Books backend & Books page |
| Member 3 | `hassangoda-rgb7` | Members & Loans backend, Loans page & Dashboard page |
| Member 4 | `faresmohd80` | Authentication backend, App shell & API helper |
| Member 5 | `beso131` | Global styling, UI helpers & Members page |
