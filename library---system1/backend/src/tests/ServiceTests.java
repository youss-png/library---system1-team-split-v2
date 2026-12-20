// FILE:  backend/src/tests/ServiceTests.java
// OWNER: shared file
// Tests for the library rules (plain Java, no libraries). TWO people own their tests:
//   - Member 2 (Books: backend + Books page):
//       Tests: empty title rejected, 0 copies rejected, cannot delete a borrowed book, cannot reduce copies below borrowed, search.
//   - Member 3 (Members and Loans: backend + Loans page):
//       Tests: borrow and return, no copies available, 5-book limit, loan period 1-60 days, return twice, data persists after restart.

package tests;

import repository.BookRepository;
import repository.LoanRepository;
import repository.MemberRepository;
import service.ApiException;
import service.LibraryService;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Simple tests with no external libraries. Run this class; it exits with code 1 if anything fails,
 * which is what makes the GitHub Action go red.
 */
public class ServiceTests {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        run("adding a book without a title is rejected", ServiceTests::emptyTitleRejected);
        run("adding a book with 0 copies is rejected", ServiceTests::zeroCopiesRejected);
        run("a member can borrow and return a book", ServiceTests::borrowAndReturn);
        run("cannot borrow when no copies are available", ServiceTests::noCopiesAvailable);
        run("a member cannot borrow more than 5 books", ServiceTests::memberLimit);
        run("loan period must be between 1 and 60 days", ServiceTests::invalidLoanPeriod);
        run("a loan cannot be returned twice", ServiceTests::returnTwice);
        run("cannot delete a book that is borrowed", ServiceTests::deleteBorrowedBook);
        run("cannot reduce copies below the number borrowed", ServiceTests::reduceCopiesBelowBorrowed);
        run("search finds books by title, author and category", ServiceTests::searchWorks);
        run("dashboard statistics count active and returned loans", ServiceTests::dashboardStatsCountReturnedLoans);
        run("data is still there after restarting the program", ServiceTests::dataPersists);

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }

    // ---------- tests ----------

    static void emptyTitleRejected() throws Exception {
        LibraryService s = newService(tempDir());
        expectError(() -> s.addBook("  ", "Author", "Cat", 2000, 1), "Title is required");
    }

    static void zeroCopiesRejected() throws Exception {
        LibraryService s = newService(tempDir());
        expectError(() -> s.addBook("Title", "Author", "Cat", 2000, 0), "Copies must be between");
    }

    static void borrowAndReturn() throws Exception {
        LibraryService s = newService(tempDir());
        int book = s.addBook("Title", "Author", "Cat", 2000, 1).getId();
        int member = s.addMember("Sara", "sara@example.com", "").getId();
        int loan = s.borrow(book, member, 14).getId();
        check(s.availableCopies(s.getBook(book)) == 0, "no copy should be left after borrowing");
        s.returnBook(loan);
        check(s.availableCopies(s.getBook(book)) == 1, "copy should be back after returning");
    }

    static void noCopiesAvailable() throws Exception {
        LibraryService s = newService(tempDir());
        int book = s.addBook("Title", "Author", "Cat", 2000, 1).getId();
        int m1 = s.addMember("A", "", "").getId();
        int m2 = s.addMember("B", "", "").getId();
        s.borrow(book, m1, 7);
        expectError(() -> s.borrow(book, m2, 7), "No copies");
    }

    static void memberLimit() throws Exception {
        LibraryService s = newService(tempDir());
        int member = s.addMember("A", "", "").getId();
        for (int i = 1; i <= LibraryService.MAX_ACTIVE_LOANS_PER_MEMBER; i++) {
            s.borrow(s.addBook("Book " + i, "Author", "Cat", 2000, 1).getId(), member, 7);
        }
        int extra = s.addBook("One too many", "Author", "Cat", 2000, 1).getId();
        expectError(() -> s.borrow(extra, member, 7), "already has");
    }

    static void invalidLoanPeriod() throws Exception {
        LibraryService s = newService(tempDir());
        int book = s.addBook("Title", "Author", "Cat", 2000, 1).getId();
        int member = s.addMember("A", "", "").getId();
        expectError(() -> s.borrow(book, member, 0), "between 1 and 60");
        expectError(() -> s.borrow(book, member, 61), "between 1 and 60");
    }

    static void returnTwice() throws Exception {
        LibraryService s = newService(tempDir());
        int book = s.addBook("Title", "Author", "Cat", 2000, 1).getId();
        int member = s.addMember("A", "", "").getId();
        int loan = s.borrow(book, member, 7).getId();
        s.returnBook(loan);
        expectError(() -> s.returnBook(loan), "already returned");
    }

    static void deleteBorrowedBook() throws Exception {
        LibraryService s = newService(tempDir());
        int book = s.addBook("Title", "Author", "Cat", 2000, 1).getId();
        int member = s.addMember("A", "", "").getId();
        s.borrow(book, member, 7);
        expectError(() -> s.deleteBook(book), "currently borrowed");
    }

    static void reduceCopiesBelowBorrowed() throws Exception {
        LibraryService s = newService(tempDir());
        int book = s.addBook("Title", "Author", "Cat", 2000, 2).getId();
        int m1 = s.addMember("A", "", "").getId();
        int m2 = s.addMember("B", "", "").getId();
        s.borrow(book, m1, 7);
        s.borrow(book, m2, 7);
        expectError(() -> s.updateBook(book, "Title", "Author", "Cat", 2000, 1), "can't be lower");
    }

    static void searchWorks() throws Exception {
        LibraryService s = newService(tempDir());
        s.addBook("Clean Code", "Robert Martin", "Programming", 2008, 1);
        s.addBook("The Hobbit", "Tolkien", "Fiction", 1937, 1);
        check(s.searchBooks("clean").size() == 1, "search by title");
        check(s.searchBooks("tolkien").size() == 1, "search by author");
        check(s.searchBooks("programming").size() == 1, "search by category");
        check(s.searchBooks("").size() == 2, "empty search returns everything");
    }

    static void dashboardStatsCountReturnedLoans() throws Exception {
        LibraryService s = newService(tempDir());
        int book = s.addBook("Stats Book", "Author", "Cat", 2000, 3).getId();
        int member1 = s.addMember("Member One", "", "").getId();
        int member2 = s.addMember("Member Two", "", "").getId();

        int returnedLoan = s.borrow(book, member1, 7).getId();
        s.borrow(book, member2, 7);
        s.returnBook(returnedLoan);

        Map<String, Integer> stats = s.stats();
        check(stats.get("titles") == 1, "one book title should be counted");
        check(stats.get("copies") == 3, "all physical copies should be counted");
        check(stats.get("available") == 2, "returned copies should be available again");
        check(stats.get("members") == 2, "both members should be counted");
        check(stats.get("activeLoans") == 1, "only the unreturned loan should be active");
        check(stats.get("returnedLoans") == 1, "the returned loan should be counted");
    }

    static void dataPersists() throws Exception {
        Path dir = tempDir();
        LibraryService first = newService(dir);
        int book = first.addBook("Saved Book", "Author", "Cat", 2000, 2).getId();
        int member = first.addMember("Saved Member", "saved@example.com", "0100").getId();
        first.borrow(book, member, 7);

        LibraryService second = newService(dir); // simulates closing and reopening the program
        check(second.getBook(book).getTitle().equals("Saved Book"), "book should still exist");
        check(second.getMember(member).getName().equals("Saved Member"), "member should still exist");
        check(second.listLoans().size() == 1, "loan should still exist");
    }

    // ---------- helpers ----------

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
        return Files.createTempDirectory("library-test");
    }

    private static LibraryService newService(Path dir) {
        BookRepository books = new BookRepository(dir.resolve("books.tsv"));
        MemberRepository members = new MemberRepository(dir.resolve("members.tsv"));
        LoanRepository loans = new LoanRepository(dir.resolve("loans.tsv"));
        books.load();
        members.load();
        loans.load();
        return new LibraryService(books, members, loans);
    }
}
