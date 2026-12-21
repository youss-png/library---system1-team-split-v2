// FILE:  backend/src/Main.java
// OWNER: Member 1 (Team Lead: GitHub setup + backend core + login)
// WHAT IT DOES:
//   Program entry point: find the fronted folder, create the repositories, create the single admin account, start the server.

import repository.BookRepository;
import repository.LoanRepository;
import repository.MemberRepository;
import repository.UserRepository;
import server.ApiServer;
import service.AuthService;
import service.LibraryService;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Library Management System - entry point.
 * Run this class, then open http://localhost:8080 in your browser.
 * Data is saved in backend/data/*.tsv so it is still there after you close the program.
 */
public class Main {
    private static final int DEFAULT_PORT = 8080;

    public static void main(String[] args) throws Exception {
        int port = readPort();
        Path frontendDir = findFrontendDir();
        // data folder sits next to the "fronted" folder: <project>/backend/data (override with LIBRARY_DATA_DIR)
        String envDataDir = System.getenv("LIBRARY_DATA_DIR");
        Path dataDir = (envDataDir != null && !envDataDir.isBlank())
                ? Paths.get(envDataDir.trim()).toAbsolutePath().normalize()
                : (frontendDir != null
                    ? frontendDir.toAbsolutePath().normalize().getParent().resolve("backend").resolve("data")
                    : Paths.get("data").toAbsolutePath());

        BookRepository books = new BookRepository(dataDir.resolve("books.tsv"));
        MemberRepository members = new MemberRepository(dataDir.resolve("members.tsv"));
        LoanRepository loans = new LoanRepository(dataDir.resolve("loans.tsv"));
        UserRepository users = new UserRepository(dataDir.resolve("users.tsv"));

        boolean firstRun = !books.fileExists() && !members.fileExists() && !loans.fileExists();
        books.load();
        members.load();
        loans.load();
        users.load();

        LibraryService service = new LibraryService(books, members, loans);
        if (firstRun) service.seedSampleData();

        // The single admin account. Set the LIBRARY_ADMIN_PASSWORD environment variable to choose its first password.
        AuthService auth = new AuthService(users, service);
        String envPassword = System.getenv("LIBRARY_ADMIN_PASSWORD");
        boolean adminCreated = auth.ensureAdmin(envPassword == null || envPassword.isBlank()
                ? AuthService.DEFAULT_ADMIN_PASSWORD : envPassword);

        new ApiServer(port, service, auth, frontendDir).start();

        System.out.println("Library Management System is running");
        System.out.println("  Open:  http://localhost:" + port);
        System.out.println("  Data:  " + dataDir);
        if (adminCreated) {
            System.out.println("  Admin account created -> username: " + AuthService.ADMIN_USERNAME
                    + "  password: " + (envPassword == null || envPassword.isBlank() ? AuthService.DEFAULT_ADMIN_PASSWORD : "(from LIBRARY_ADMIN_PASSWORD)"));
            System.out.println("  Change the admin password after your first login.");
        }
        if (frontendDir == null) System.out.println("  Warning: 'fronted' folder not found, only the API is available.");
    }

    private static int readPort() {
        String envPort = System.getenv("PORT");
        if (envPort == null || envPort.isBlank()) return DEFAULT_PORT;
        try {
            int parsed = Integer.parseInt(envPort.trim());
            return parsed > 0 && parsed <= 65535 ? parsed : DEFAULT_PORT;
        } catch (NumberFormatException e) {
            return DEFAULT_PORT;
        }
    }

    /** Looks for the fronted folder whether the program is started from the project root or from backend/. */
    private static Path findFrontendDir() {
        String[] candidates = {"fronted", "../fronted", "library---system1/fronted"};
        for (String c : candidates) {
            Path p = Paths.get(c);
            if (Files.isRegularFile(p.resolve("index.html"))) return p;
        }
        return null;
    }
}
