# UML Diagrams & System Models
## Library Management System

All diagrams below are written in **Mermaid** and render natively on GitHub. They are derived directly from the repository source code.

---

## 1. Use Case Diagram

```mermaid
flowchart LR
    Guest(["Guest"])
    User(["Member (USER)"])
    Admin(["Administrator (ADMIN)"])

    subgraph LMS["Library Management System"]
        UC1(["Register Account"])
        UC2(["Log In (Username or Email)"])
        UC3(["Log Out"])
        UC4(["Change Password"])
        UC5(["Browse & Search Books"])
        UC6(["Borrow Book (Self)"])
        UC7(["View Own Loans"])
        UC8(["Return Own Loan"])
        UC9(["View Dashboard Statistics"])
        UC10(["Add / Edit / Delete Books"])
        UC11(["Add / Edit / Delete Members"])
        UC12(["View All Loans"])
        UC13(["Borrow Book (Any Member)"])
        UC14(["Return Any Loan"])
    end

    Guest --> UC1
    Guest --> UC2

    User --> UC2
    User --> UC3
    User --> UC4
    User --> UC5
    User --> UC6
    User --> UC7
    User --> UC8

    Admin --> UC2
    Admin --> UC3
    Admin --> UC4
    Admin --> UC5
    Admin --> UC9
    Admin --> UC10
    Admin --> UC11
    Admin --> UC12
    Admin --> UC13
    Admin --> UC14
```

---

## 2. Sequence Diagrams

### 2.1 User / Admin Login (Username or Unique Email)

```mermaid
sequenceDiagram
    actor Client as User / Browser
    participant API as ApiHandler
    participant Auth as AuthService
    participant Users as UserRepository
    participant Lib as LibraryService
    participant Views as JsonViews

    Client->>API: POST /api/auth/login (username, password)
    API->>Auth: login(usernameOrEmail, password)
    Auth->>Users: findByUsername(input)
    alt Username not found and input contains "@"
        Auth->>Lib: findMember(u.getMemberId())
        Note over Auth,Lib: Finds unique non-admin user matching member email
    end
    Auth->>Auth: verify PBKDF2WithHmacSHA256 (MessageDigest.isEqual)
    alt Invalid credentials
        Auth-->>API: throw ApiException(401, "Wrong username or password")
        API-->>Client: 401 {"error":"Wrong username or password"}
    else Valid credentials
        Auth->>Auth: generate 32-byte Base64URL token & store in sessions map
        Auth-->>API: sessionToken
        API->>Views: user(authenticatedUser, service)
        Views-->>API: user JSON
        API-->>Client: 200 Set-Cookie session=... + {user fields, token}
    end
```

### 2.2 Borrow Book Flow

```mermaid
sequenceDiagram
    actor Client as User / Admin Browser
    participant API as ApiHandler
    participant Auth as AuthService
    participant Lib as LibraryService
    participant Books as BookRepository
    participant Members as MemberRepository
    participant Loans as LoanRepository

    Client->>API: POST /api/loans (bookId, memberId?, days) + Token/Cookie
    API->>Auth: userForToken(token)
    alt Not authenticated
        API-->>Client: 401 {"error":"Please log in first"}
    else Authenticated
        Note over API: Admin uses requested memberId; USER is restricted to own memberId
        API->>Lib: borrow(bookId, memberId, days)
        Lib->>Books: findById(bookId)
        Lib->>Members: findById(memberId)
        Lib->>Lib: Validate days (1..60), availableCopies > 0, activeLoans < 5
        alt Validation fails
            Lib-->>API: throw ApiException(400/404)
            API-->>Client: 400/404 {"error":"..."}
        else Valid loan request
            Lib->>Loans: save(new Loan(nextId, bookId, memberId, today, today+days, null))
            Loans-->>Lib: saved Loan (persisted atomically to loans.tsv)
            Lib-->>API: Loan
            API-->>Client: 200 Loan JSON (status: "active")
        end
    end
```

### 2.3 Return Book Flow

```mermaid
sequenceDiagram
    actor Client as User / Admin Browser
    participant API as ApiHandler
    participant Auth as AuthService
    participant Lib as LibraryService
    participant Loans as LoanRepository

    Client->>API: POST /api/loans/{id}/return + Token/Cookie
    API->>Auth: userForToken(token)
    API->>Lib: findLoan(loanId)
    alt Loan not found
        API-->>Client: 404 {"error":"Loan not found"}
    else Regular user returning another member's loan
        API-->>Client: 403 {"error":"This isn't your loan"}
    else Authorized
        API->>Lib: returnBook(loanId)
        alt Already returned
            Lib-->>API: throw ApiException(400, "This book was already returned")
            API-->>Client: 400 {"error":"This book was already returned"}
        else Active or overdue loan
            Lib->>Loans: setReturnDate(today) & save(loan)
            Loans-->>Lib: updated Loan (persisted atomically to loans.tsv)
            Lib-->>API: Loan
            API-->>Client: 200 Loan JSON (status: "returned")
        end
    end
```

---

## 3. Class Diagram (Backend)

```mermaid
classDiagram
    class Book {
        -int id
        -String title
        -String author
        -String category
        -int year
        -int copies
        +getId() int
        +getTitle() String
        +getAuthor() String
        +getCategory() String
        +getYear() int
        +getCopies() int
    }

    class Member {
        -int id
        -String name
        -String email
        -String phone
        +getId() int
        +getName() String
        +getEmail() String
        +getPhone() String
    }

    class Loan {
        -int id
        -int bookId
        -int memberId
        -LocalDate loanDate
        -LocalDate dueDate
        -LocalDate returnDate
        +isReturned() boolean
        +isOverdue() boolean
        +getStatus() String
    }

    class Role {
        <<enumeration>>
        ADMIN
        USER
    }

    class User {
        -int id
        -String username
        -String passwordHash
        -Role role
        -int memberId
        +isAdmin() boolean
        +setPasswordHash(hash) void
    }

    class BaseRepository~T~ {
        <<abstract>>
        -List~T~ items
        -Path file
        +load() void
        +findAll() List~T~
        +findById(id) Optional~T~
        +save(item) T
        +delete(id) boolean
        +nextId() int
    }

    class BookRepository
    class MemberRepository
    class LoanRepository
    class UserRepository {
        +findByUsername(username) Optional~User~
    }

    class TsvFile {
        +read(file) List~String[]~
        +write(file, rows) void
    }

    class LibraryService {
        +int MAX_ACTIVE_LOANS_PER_MEMBER = 5
        +searchBooks(query) List~Book~
        +addBook(...) Book
        +updateBook(...) Book
        +deleteBook(id) void
        +availableCopies(book) int
        +listMembers() List~Member~
        +addMember(...) Member
        +updateMember(...) Member
        +deleteMember(id) void
        +listLoans() List~Loan~
        +listLoansForMember(memberId) List~Loan~
        +borrow(bookId, memberId, days) Loan
        +returnBook(loanId) Loan
        +stats() Map~String, Integer~
        +seedSampleData() void
    }

    class AuthService {
        +String ADMIN_USERNAME = "admin"
        +ensureAdmin(password) boolean
        +register(fullName, email, username, password) User
        +login(usernameOrEmail, password) String
        +logout(token) void
        +userForToken(token) User
        +changePassword(user, current, newPassword) void
        +deleteByMemberId(memberId) void
    }

    class ApiException {
        -int status
        +getStatus() int
        +badRequest(msg) ApiException
        +notFound(msg) ApiException
        +unauthorized(msg) ApiException
        +forbidden(msg) ApiException
    }

    class ApiServer {
        -HttpServer server
        +start() void
    }

    class ApiHandler {
        +handle(exchange) void
    }

    class StaticHandler {
        +handle(exchange) void
    }

    class JsonViews {
        +book(b, service) String
        +member(m, service) String
        +loan(l, service) String
        +user(u, service) String
        +stats(stats) String
    }

    class Json {
        +str(s) String
        +array(items) String
        +ok() String
        +error(message) String
    }

    User --> Role
    BaseRepository <|-- BookRepository
    BaseRepository <|-- MemberRepository
    BaseRepository <|-- LoanRepository
    BaseRepository <|-- UserRepository
    BaseRepository ..> TsvFile : persists via
    BookRepository ..> Book
    MemberRepository ..> Member
    LoanRepository ..> Loan
    UserRepository ..> User

    LibraryService --> BookRepository
    LibraryService --> MemberRepository
    LibraryService --> LoanRepository
    LibraryService ..> ApiException : throws

    AuthService --> UserRepository
    AuthService --> LibraryService
    AuthService ..> ApiException : throws

    ApiServer *-- ApiHandler
    ApiServer *-- StaticHandler
    ApiHandler --> LibraryService
    ApiHandler --> AuthService
    ApiHandler ..> JsonViews
    JsonViews ..> Json
```

---

## 4. Entity-Relationship (Data) Diagram

```mermaid
erDiagram
    USER ||--o| MEMBER : "linked to (memberId=0 for ADMIN)"
    MEMBER ||--o{ LOAN : "borrows"
    BOOK ||--o{ LOAN : "is borrowed in"

    USER {
        int id PK
        string username UK
        string passwordHash
        string role "ADMIN | USER"
        int memberId FK
    }

    MEMBER {
        int id PK
        string name
        string email
        string phone
    }

    BOOK {
        int id PK
        string title
        string author
        string category
        int year
        int copies
    }

    LOAN {
        int id PK
        int bookId FK
        int memberId FK
        date loanDate
        date dueDate
        date returnDate "nullable"
    }
```

---

## 5. System Architecture & Deployment Diagram

```mermaid
flowchart TB
    Browser["User Browser (HTML / CSS / JS)"]

    subgraph Pages["GitHub Pages (Live Frontend: /docs)"]
        UI["UI Shell (index.html, login.html, views)"]
        ClientAPI["api.js Router"]
        LocalAPI["local-api.js (localStorage + Web Crypto)"]
    end

    subgraph JavaHost["Local or Docker/Render Host (library---system1/)"]
        HttpSrv["ApiServer (JDK 17 HttpServer, 8 threads)"]
        Static["StaticHandler (fronted/)"]
        Rest["ApiHandler (/api, CORS, Cookie/Bearer)"]
        Services["AuthService & LibraryService"]
        Repos["BaseRepository Subclasses"]
        TSV[("TSV Files: books, members, loans, users")]
    end

    Browser --> UI
    UI --> ClientAPI
    ClientAPI -- "Static Pages mode (default on github.io)" --> LocalAPI
    ClientAPI -- "Direct or ?api=<backend-url>" --> HttpSrv
    HttpSrv --> Static
    HttpSrv --> Rest
    Rest --> Services
    Services --> Repos
    Repos --> TSV
```

---

## 6. Loan Lifecycle State Diagram

```mermaid
stateDiagram-v2
    [*] --> Active : borrow(bookId, memberId, days)
    Active --> Returned : returnBook(loanId)
    Active --> Overdue : dueDate < today
    Overdue --> Returned : returnBook(loanId)
    Returned --> [*]
```
