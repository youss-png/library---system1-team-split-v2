# Library Management System

A small library app: manage books, members and loans. The backend is plain Java (no Spring Boot, no database)
and the frontend is HTML, CSS and JavaScript.

## Accounts and login
- **Admin:** exactly one account. Username `admin`, first password `admin123` (created automatically the first time the program runs).
  Change it right after your first login with "Change password", or set the `LIBRARY_ADMIN_PASSWORD` environment variable before the first run.
- **Users:** anyone can press "Create account" on the login page, then sign in with it whenever they want. A new account is always a regular user, and it also creates a library member for that person.
- What each role can do:

| | Admin | User |
|---|---|---|
| Dashboard and Members pages | yes | no |
| Add / edit / delete books | yes | no |
| See and search books | yes | yes |
| Borrow a book | for any member | for themselves |
| See loans | all loans | only their own |
| Return a book | any loan | only their own |

- Passwords are saved as salted hashes in `backend/data/users.tsv`, never as plain text. Logging in uses a session cookie, so restarting the server logs everyone out (accounts are kept).

## Features
- Books: add, edit, delete, search by title / author / category, see how many copies are available
- Members: add, edit, delete, see how many books each member has
- Loans: lend a book, mark it returned, filter by On loan / Overdue / Returned
- Dashboard with live numbers
- Data is saved to `backend/data/*.tsv`, so it is still there after you close and reopen the program

## Run it
1. Open the project in IntelliJ IDEA (JDK 17 or newer).
2. Run `backend/src/Main.java`.
3. Open http://localhost:8080 in your browser and sign in (or create an account).

Or from the terminal, in the project root:

```
mkdir -p backend/out
javac -d backend/out $(find backend/src -name "*.java")
java -cp backend/out Main
```

## Project structure
```
backend/src
  Main.java                  starts everything
  model/                     Book, Member, Loan, User
  repository/                reads/writes the data files
  service/                   business rules (LibraryService) and accounts/login (AuthService)
  server/                    HTTP server, REST API, static files
  util/                      JSON and file helpers
fronted/
  login.html                 sign in / create account
  index.html                 the app (after login)
  css/style.css
  js/                        api.js, ui.js and one file per page
.github/workflows/build.yml  GitHub Actions: compile + smoke test
```

## REST API
Everything except `/api/auth/login` and `/api/auth/register` needs a login. Admin-only routes answer 403 to normal users.

| Method | Path | Purpose |
|---|---|---|
| POST | /api/auth/register | create a user account |
| POST | /api/auth/login, /logout | sign in / out |
| GET | /api/auth/me | who is logged in |
| POST | /api/auth/password | change own password |
| GET | /api/stats | dashboard numbers |
| GET / POST | /api/books | list (`?q=` to search) / add |
| PUT / DELETE | /api/books/{id} | edit / delete |
| GET / POST | /api/members | list / add |
| PUT / DELETE | /api/members/{id} | edit / delete |
| GET / POST | /api/loans | list / lend a book |
| POST | /api/loans/{id}/return | mark returned |
