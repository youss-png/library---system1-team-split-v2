# Library Management System

The application source code is in [`library---system1/`](./library---system1/README.md).

## GitHub Pages vs. hosted Java backend

GitHub Pages only serves static files and cannot run Java directly. This repository now supports **both** modes:

1. **GitHub Pages (works immediately):** Opening the GitHub Pages link automatically runs in browser mode using [`docs/js/local-api.js`](./docs/js/local-api.js) (`localStorage` per browser, default admin: `admin` / `admin123`). Sign in, registration, books, members, loans, and dashboard stats all work with no `Request failed` error.
2. **Real shared Java backend:** Deploy `library---system1/` using [`library---system1/Dockerfile`](./library---system1/Dockerfile) or [`render.yaml`](./render.yaml) (supports `PORT`, `LIBRARY_DATA_DIR`, `LIBRARY_ADMIN_PASSWORD`, and `LIBRARY_ALLOWED_ORIGINS`), then connect it from the login page (`Connect Java server`) or open the Pages URL with `?api=https://your-backend-url`.

See the [application README](./library---system1/README.md) for local Java setup and run instructions.

## Continuous integration

The root-level GitHub Actions workflow at [`.github/workflows/build.yml`](./.github/workflows/build.yml) compiles the Java backend, runs the service and authentication tests, and performs an HTTP smoke test on every relevant push or pull request.

The application uses JDK 17 and stores runtime data locally in `library---system1/backend/data/`, which is excluded from Git.
