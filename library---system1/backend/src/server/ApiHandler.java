// FILE:  backend/src/server/ApiHandler.java
// OWNER: shared file
// The REST API router under /api. THREE people add their own sections to this file:
//   - Member 1 (Team Lead: GitHub setup + backend core + login):
//       handle(), login check, auth routes (login, register, logout, me, password), requireAdmin, and the helpers (readCookie, text, number, id, parseForm, send).
//   - Member 2 (Books: backend + Books page):
//       The books() routes: list/search, add, edit, delete (admin only except GET).
//   - Member 3 (Members and Loans: backend + Loans page):
//       The members() routes, the loans() routes (users only see / return their own), and the stats route.
//
// This file is empty on purpose. Write it as part of your task, on your own branch.
