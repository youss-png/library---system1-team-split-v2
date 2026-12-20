# Library Management System

The application source code is in [`library---system1/`](./library---system1/README.md).

## Important: GitHub Pages is not the running application

This project has a Java 17 backend that serves the HTML/CSS/JavaScript frontend and provides its API. GitHub Pages only serves static files; it does not run the Java server or the file-based data store. The complete login, books, members, loans and dashboard features must run on a Java-capable host.

See the [application README](./library---system1/README.md) for setup and run instructions.

## Continuous integration

The root-level GitHub Actions workflow at [`.github/workflows/build.yml`](./.github/workflows/build.yml) compiles the Java backend, runs the service and authentication tests, and performs an HTTP smoke test on every relevant push or pull request.

The application uses JDK 17 and stores runtime data locally in `library---system1/backend/data/`, which is excluded from Git.
