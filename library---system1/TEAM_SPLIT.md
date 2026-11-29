# Who owns what

Every code file (backend AND frontend) is empty on purpose. Each member writes their own files, on their own branch,
and opens a Pull Request. Every empty file starts with a comment saying who owns it and exactly what goes in it.
The frontend is split between all five members, so nobody carries it alone.

## Member 1 - Team Lead: GitHub setup + backend core + login
| Area | Files |
|---|---|
| GitHub management | `.github/` (workflow, PR template), `scripts/`, `README.md`, `.gitignore`, `TEAM_SPLIT.md` |
| Backend core | `Main.java`, `util/Json.java`, `util/TsvFile.java`, `repository/BaseRepository.java`, `server/ApiServer.java`, `server/StaticHandler.java`, `service/ApiException.java` |
| Backend login | `model/User.java`, `repository/UserRepository.java`, `service/AuthService.java`, `tests/AuthTests.java` |
| Shared backend | `ApiHandler.java` (login check, auth routes, helpers), `JsonViews.java` (`user()`) |
| Frontend: login | `fronted/login.html`, `fronted/css/login.css`, `fronted/js/login.js`, `fronted/js/session.js` |

## Member 2 - Books: backend + Books page
| Area | Files |
|---|---|
| Backend | `model/Book.java`, `repository/BookRepository.java` |
| Shared backend | `LibraryService.java` (books section), `ApiHandler.java` (`books()` routes), `JsonViews.java` (`book()`, `books()`), `ServiceTests.java` (book tests) |
| Frontend | `fronted/js/books.js` |

## Member 3 - Members and Loans: backend + Loans page
| Area | Files |
|---|---|
| Backend | `model/Member.java`, `model/Loan.java`, `repository/MemberRepository.java`, `repository/LoanRepository.java` |
| Shared backend | `LibraryService.java` (members, loans, stats, sample data), `ApiHandler.java` (`members()`, `loans()`, stats), `JsonViews.java` (`member()`, `loan()`, `stats()`), `ServiceTests.java` (loan tests) |
| Frontend | `fronted/js/loans.js` |

## Member 4 - Frontend: app shell, API helper, Dashboard
| Area | Files |
|---|---|
| Frontend | `fronted/index.html`, `fronted/js/app.js`, `fronted/js/api.js`, `fronted/js/dashboard.js` |

## Member 5 - Frontend: styling, UI helpers, Members page
| Area | Files |
|---|---|
| Frontend | `fronted/css/style.css`, `fronted/js/ui.js`, `fronted/js/members.js` |

## Suggested Issues (numbers from `github-issues.md`)
| Member | Improvement issues | Also create |
|---|---|---|
| 1 | 1, 2, 3, 4 | "Write backend core", "Write login (backend + page)" |
| 2 | 5, 6, 7, 11 (category filter on the Books page) | "Write Books backend", "Write Books page" |
| 3 | 8, 9, 10, 15 (late days on the Loans page) | "Write Members and Loans backend", "Write Loans page" |
| 4 | 12, 13 | "Write app shell and API helper", "Write Dashboard" |
| 5 | 14, 16 | "Write styling and UI helpers", "Write Members page" |

Each "Write ..." Issue is one Pull Request. Your commits and Pull Requests then match your own Issues.

## How the frontend pieces fit together (so everyone can work at the same time)
Each page file defines one global object, and `app.js` uses them:
| Global | Defined in | Has |
|---|---|---|
| `API` | `api.js` (M4) | `get`, `post`, `put`, `del` |
| `Session` | `session.js` (M1) | `user`, `isAdmin()` |
| `UI` | `ui.js` (M5) | `esc`, `toast`, `openForm`, `confirmDialog`, `formatDate`, ... |
| `DashboardView` | `dashboard.js` (M4) | `title`, `actions()`, `render(container)` |
| `BookView` | `books.js` (M2) | same three |
| `MemberView` | `members.js` (M5) | same three |
| `LoanView` | `loans.js` (M3) | same three |

The comment at the top of each file lists which API addresses it calls. The backend addresses are listed in `README.md`.

## Shared files: how to avoid conflicts
`LibraryService.java`, `ApiHandler.java`, `JsonViews.java` and `ServiceTests.java` are edited by more than one person.
- Each person adds only their own methods, in their own section.
- Work on your own branch, open a Pull Request, and pull `main` before you start a new task.
- Merge small Pull Requests often, so two people don't change the same lines at the same time.

## Note about GitHub Actions
The workflow compiles the backend and runs the tests. It stays red until the backend is written, and turns green once the team finishes it.

## Reference
The complete working project (`library---system1.zip`) is the reference: read it, understand it, and write your own part. Be ready to explain your files to the doctor.
