# Team Module Ownership (`TEAM_SPLIT.md`)

All backend and frontend modules listed below are implemented in this repository. Each team member is responsible for understanding, demonstrating, and maintaining their assigned files for Phase 2 evaluation.

See [`../documentation/SRS.md`](../documentation/SRS.md), [`../documentation/TECHNICAL_DOCS.md`](../documentation/TECHNICAL_DOCS.md), [`../documentation/UML_DIAGRAMS.md`](../documentation/UML_DIAGRAMS.md), and [`../documentation/SCRUM_NOTES.md`](../documentation/SCRUM_NOTES.md) for complete documentation.

## Member 1 — Team Lead (`youss-png`): GitHub setup + backend core + login + stats
| Area | Files |
|---|---|
| GitHub & CI/CD | `.github/` (workflow, PR template), `scripts/`, `README.md`, `Dockerfile`, `render.yaml`, `TEAM_SPLIT.md` |
| Backend core | `Main.java`, `util/Json.java`, `util/TsvFile.java`, `repository/BaseRepository.java`, `server/ApiServer.java`, `server/StaticHandler.java`, `service/ApiException.java` |
| Backend login & stats | `model/User.java`, `repository/UserRepository.java`, `service/AuthService.java`, `tests/AuthTests.java`, `LibraryService.stats()` |
| Shared backend | `ApiHandler.java` (auth, CORS, Bearer/cookie helpers, routing), `JsonViews.java` (`user()`, `stats()`) |
| Frontend: login | `fronted/login.html`, `fronted/css/login.css`, `fronted/js/login.js`, `fronted/js/session.js` |

## Member 2 (`mansournada090`): Books backend + Books page
| Area | Files |
|---|---|
| Backend | `model/Book.java`, `repository/BookRepository.java` |
| Shared backend | `LibraryService.java` (books section), `ApiHandler.java` (`books()` routes), `JsonViews.java` (`book()`, `books()`), `ServiceTests.java` (book tests) |
| Frontend | `fronted/js/books.js` |

## Member 3 (`hassangoda-rgb7`): Members & Loans backend + Loans & Dashboard pages
| Area | Files |
|---|---|
| Backend | `model/Member.java`, `model/Loan.java`, `repository/MemberRepository.java`, `repository/LoanRepository.java` |
| Shared backend | `LibraryService.java` (members, loans, sample data), `ApiHandler.java` (`members()`, `loans()`), `JsonViews.java` (`member()`, `loan()`), `ServiceTests.java` (loan tests) |
| Frontend | `fronted/js/loans.js`, `fronted/js/dashboard.js` |

## Member 4 (`faresmohd80`): Frontend app shell, API helper & Authentication PR
| Area | Files |
|---|---|
| Frontend | `fronted/index.html`, `fronted/js/app.js`, `fronted/js/api.js` |
| Backend | Authentication PR `#34` (`feature/authentication`) |

## Member 5 (`beso131`): Frontend styling, UI helpers & Members page
| Area | Files |
|---|---|
| Frontend | `fronted/css/style.css`, `fronted/js/ui.js`, `fronted/js/members.js` |

## Frontend Module Contracts
| Global | Defined in | Responsibility |
|---|---|---|
| `API` | `api.js` | `get`, `post`, `put`, `del`, token helpers (Java server or `LocalAPI`) |
| `LocalAPI` | `local-api.js` | Browser-side mirror of REST API for GitHub Pages mode |
| `Session` | `session.js` | `user`, `isAdmin()` |
| `UI` | `ui.js` | `esc`, `toast`, `openForm`, `confirmDialog`, `empty`, date helpers |
| `DashboardView` | `dashboard.js` | `title`, `actions()`, `render(container)` |
| `BookView` | `books.js` | `title`, `actions()`, `render(container)` |
| `MemberView` | `members.js` | `title`, `actions()`, `render(container)` |
| `LoanView` | `loans.js` | `title`, `actions()`, `render(container)` |
