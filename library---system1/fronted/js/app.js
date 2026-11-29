// FILE:  fronted/js/app.js
// OWNER: Member 4 (Frontend: app shell, API helper, Dashboard)
// GOES HERE:
//   Navigation. Keeps VIEWS = { dashboard, books, members, loans } (the view objects from the other files).
//   On load: GET /api/auth/me (if not logged in, go to login.html), fill the user box, build the menu by role
//   (admin: Dashboard, Books, Members, Loans. user: Books, My loans), show the page named in the URL hash (#books).
//   Also: Change password popup (POST /api/auth/password) and Log out (POST /api/auth/logout).
//
// This file is empty on purpose. Write it as part of your task, on your own branch.
