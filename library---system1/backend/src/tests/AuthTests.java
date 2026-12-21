// FILE:  backend/src/tests/AuthTests.java
// OWNER: Member 1 (Team Lead: GitHub setup + backend core + login)
// WHAT IT DOES:
//   Tests for sign-up, login, single admin, sessions, password change, persistence.

package tests;

import model.User;
import repository.BookRepository;
import repository.LoanRepository;
import repository.MemberRepository;
import repository.UserRepository;
import service.ApiException;
import service.AuthService;
import service.LibraryService;

import java.nio.file.Files;
import java.nio.file.Path;

/** Tests for sign-up, login, the single admin and sessions. Exits with code 1 if anything fails. */
public class AuthTests {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        run("sign-up creates a normal user and a linked member", AuthTests::signUpCreatesUser);
        run("a new user can log in with the password they chose", AuthTests::loginWorks);
        run("wrong password and unknown user are rejected", AuthTests::wrongLogin);
        run("usernames are unique (ignoring upper/lower case)", AuthTests::duplicateUsername);
        run("sign-up rejects bad usernames and short passwords", AuthTests::signUpValidation);
        run("there is only one admin, and sign-up can't create another", AuthTests::singleAdmin);
        run("the admin can log in", AuthTests::adminLogin);
        run("logging out ends the session", AuthTests::logoutEndsSession);
        run("changing the password works", AuthTests::changePassword);
        run("passwords are not stored in plain text", AuthTests::passwordNotPlain);
        run("accounts survive a restart", AuthTests::accountsPersist);
        run("deleting a member removes their login account", AuthTests::deleteMemberRemovesAccount);
        run("a user can log in with their unique email", AuthTests::loginByEmailWorks);

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }

    static void signUpCreatesUser() throws Exception {
        Ctx c = new Ctx(tempDir());
        User u = c.auth.register("Sara Ahmed", "sara@example.com", "sara", "secret123");
        check(u.getRole() == User.Role.USER, "role should be USER");
        check(c.library.getMember(u.getMemberId()).getName().equals("Sara Ahmed"), "linked member should exist");
    }

    static void loginWorks() throws Exception {
        Ctx c = new Ctx(tempDir());
        c.auth.register("Sara", "", "sara", "secret123");
        String token = c.auth.login("SARA", "secret123");
        check(c.auth.userForToken(token).getUsername().equals("sara"), "token should map to the user");
    }

    static void loginByEmailWorks() throws Exception {
        Ctx c = new Ctx(tempDir());
        c.auth.register("Sara Ahmed", "sara@nu.edu.eg", "sara", "secret123");
        String token = c.auth.login("SARA@NU.EDU.EG", "secret123");
        check(c.auth.userForToken(token).getUsername().equals("sara"), "email login should map to user");
        expectError(() -> c.auth.login("sara@nu.edu.eg", "wrongpass"), "Wrong username or password");
    }

    static void wrongLogin() throws Exception {
        Ctx c = new Ctx(tempDir());
        c.auth.register("Sara", "", "sara", "secret123");
        expectError(() -> c.auth.login("sara", "wrongpass"), "Wrong username or password");
        expectError(() -> c.auth.login("nobody", "secret123"), "Wrong username or password");
    }

    static void duplicateUsername() throws Exception {
        Ctx c = new Ctx(tempDir());
        c.auth.register("Sara", "", "sara", "secret123");
        expectError(() -> c.auth.register("Other", "", "SARA", "secret123"), "already taken");
    }

    static void signUpValidation() throws Exception {
        Ctx c = new Ctx(tempDir());
        expectError(() -> c.auth.register("A", "", "ab", "secret123"), "Username must be");
        expectError(() -> c.auth.register("A", "", "has space", "secret123"), "Username must be");
        expectError(() -> c.auth.register("A", "", "valid_name", "123"), "at least 6");
        expectError(() -> c.auth.register("", "", "valid_name", "secret123"), "Full name");
        expectError(() -> c.auth.register("A", "not-an-email", "valid_name", "secret123"), "valid email");
    }

    static void singleAdmin() throws Exception {
        Ctx c = new Ctx(tempDir());
        check(c.auth.ensureAdmin("adminpass1"), "first call creates the admin");
        check(!c.auth.ensureAdmin("another1"), "second call must not create another admin");
        long admins = c.users.findAll().stream().filter(User::isAdmin).count();
        check(admins == 1, "there must be exactly one admin");
        expectError(() -> c.auth.register("Fake", "", "admin", "secret123"), "already taken");
    }

    static void adminLogin() throws Exception {
        Ctx c = new Ctx(tempDir());
        c.auth.ensureAdmin("adminpass1");
        User admin = c.auth.userForToken(c.auth.login("admin", "adminpass1"));
        check(admin.isAdmin(), "should be the admin");
    }

    static void logoutEndsSession() throws Exception {
        Ctx c = new Ctx(tempDir());
        c.auth.register("Sara", "", "sara", "secret123");
        String token = c.auth.login("sara", "secret123");
        c.auth.logout(token);
        check(c.auth.userForToken(token) == null, "token should no longer work");
    }

    static void changePassword() throws Exception {
        Ctx c = new Ctx(tempDir());
        User u = c.auth.register("Sara", "", "sara", "secret123");
        expectError(() -> c.auth.changePassword(u, "wrong", "newsecret1"), "current password is wrong");
        c.auth.changePassword(u, "secret123", "newsecret1");
        c.auth.login("sara", "newsecret1");
        expectError(() -> c.auth.login("sara", "secret123"), "Wrong username or password");
    }

    static void passwordNotPlain() throws Exception {
        Path dir = tempDir();
        Ctx c = new Ctx(dir);
        c.auth.register("Sara", "", "sara", "secret123");
        String file = Files.readString(dir.resolve("users.tsv"));
        check(!file.contains("secret123"), "the file must not contain the plain password");
    }

    static void accountsPersist() throws Exception {
        Path dir = tempDir();
        new Ctx(dir).auth.register("Sara", "", "sara", "secret123");
        Ctx again = new Ctx(dir); // simulates closing and reopening the program
        again.auth.login("sara", "secret123");
    }

    static void deleteMemberRemovesAccount() throws Exception {
        Ctx c = new Ctx(tempDir());
        User u = c.auth.register("Sara", "", "sara", "secret123");
        String token = c.auth.login("sara", "secret123");
        c.library.deleteMember(u.getMemberId());
        c.auth.deleteByMemberId(u.getMemberId());
        check(c.auth.userForToken(token) == null, "session should be gone");
        expectError(() -> c.auth.login("sara", "secret123"), "Wrong username or password");
    }

    // ---------- helpers ----------

    private static class Ctx {
        final LibraryService library;
        final AuthService auth;
        final UserRepository users;

        Ctx(Path dir) {
            BookRepository books = new BookRepository(dir.resolve("books.tsv"));
            MemberRepository members = new MemberRepository(dir.resolve("members.tsv"));
            LoanRepository loans = new LoanRepository(dir.resolve("loans.tsv"));
            users = new UserRepository(dir.resolve("users.tsv"));
            books.load(); members.load(); loans.load(); users.load();
            library = new LibraryService(books, members, loans);
            auth = new AuthService(users, library);
        }
    }

    private interface Body { void run() throws Exception; }

    private static void run(String name, Body body) {
        try {
            body.run();
            passed++;
            System.out.println("  PASS  " + name);
        } catch (Throwable t) {
            failed++;
            System.out.println("  FAIL  " + name + "  ->  " + t.getMessage());
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void expectError(Body body, String messagePart) throws Exception {
        try {
            body.run();
        } catch (ApiException e) {
            check(e.getMessage().contains(messagePart),
                    "expected error containing \"" + messagePart + "\" but got \"" + e.getMessage() + "\"");
            return;
        }
        throw new AssertionError("expected an error containing \"" + messagePart + "\" but nothing was thrown");
    }

    private static Path tempDir() throws Exception {
        return Files.createTempDirectory("library-auth-test");
    }
}
