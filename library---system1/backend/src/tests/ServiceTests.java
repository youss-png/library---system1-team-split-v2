// FILE:  backend/src/tests/ServiceTests.java
// OWNER: shared file
// Tests for the library rules (plain Java, no libraries). TWO people own their tests:
//   - Member 2 (Books: backend + Books page):
//       Tests: empty title rejected, 0 copies rejected, cannot delete a borrowed book, cannot reduce copies below borrowed, search.
//   - Member 3 (Members and Loans: backend + Loans page):
//       Tests: borrow and return, no copies available, 5-book limit, loan period 1-60 days, return twice, data persists after restart.

package tests;

import model.Book;
import model.Loan;
import model.Member;
import repository.BookRepository;
import repository.LoanRepository;
import repository.MemberRepository;
import service.ApiException;
import service.LibraryService;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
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
        run("adding a book without an author is rejected", ServiceTests::emptyAuthorRejected);
        run("adding a book with an invalid year is rejected", ServiceTests::invalidBookYearRejected);
        run("adding a book with 0 copies is rejected", ServiceTests::zeroCopiesRejected);
        run("a book can be updated and deleted when not borrowed", ServiceTests::updateAndDeleteBook);
        run("member CRUD validates name/email and persists changes", ServiceTests::memberCrudAndValidation);
        run("cannot delete a member who has an active loan", ServiceTests::deleteMemberWithActiveLoan);
        run("a member can borrow and return a book", ServiceTests::borrowAndReturn);
        run("cannot borrow nonexistent book or member", ServiceTests::borrowNonexistentEntities);
        run("cannot borrow when no copies are available", ServiceTests::noCopiesAvailable);
        run("a member cannot borrow more than 5 books", ServiceTests::memberLimit);
        run("loan period must be between 1 and 60 days", ServiceTests::invalidLoanPeriod);
        run("a loan cannot be returned twice", ServiceTests::returnTwice);
        run("loans are scoped properly per member", ServiceTests::loansScopedPerMember);
        run("overdue loans are detected and counted in stats", ServiceTests::overdueLoansDetectedAndCounted);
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

    static void emptyAuthorRejected() throws Exception {
        LibraryService s = newService(tempDir());
        expectError(() -> s.addBook("Title", "  ", "Cat", 2000, 1), "Author is required");
    }

    static void invalidBookYearRejected() throws Exception {
        LibraryService s = newService(tempDir());
        expectError(() -> s.addBook("Title", "Author", "Cat", 999, 1), "valid publication year");
        expectError(() -> s.addBook("Title", "Author", "Cat", LocalDate.now().getYear() + 5, 1), "valid publication year");
    }

    static void zeroCopiesRejected() throws Exception {
        LibraryService s = newService(tempDir());
        expectError(() -> s.addBook("Title", "Author", "Cat", 2000, 0), "Copies must be between");
    }

    static void updateAndDeleteBook() throws Exception {
        LibraryService s = newService(tempDir());
        Book added = s.addBook("Old Title", "Author A", "Cat A", 2001, 2);
        Book updated = s.updateBook(added.getId(), "New Title", "Author B", "Cat B", 2020, 4);
        check(updated.getTitle().equals("New Title"), "title should be updated");
        check(updated.getAuthor().equals("Author B"), "author should be updated");
        check(updated.getCopies() == 4, "copies should be updated");
        s.deleteBook(added.getId());
        expectError(() -> s.getBook(added.getId()), "Book not found");
    }

    static void memberCrudAndValidation() throws Exception {
        LibraryService s = newService(tempDir());
        expectError(() -> s.addMember("  ", "a@example.com", "010"), "Name is required");
        expectError(() -> s.addMember("Sara", "not-an-email", "010"), "valid email");
        Member m = s.addMember("Sara", "sara@example.com", "0100");
        Member updated = s.updateMember(m.getId(), "Sara Ali", "sara.ali@example.com", "0111");
        check(updated.getName().equals("Sara Ali"), "member name should update");
        check(updated.getEmail().equals("sara.ali@example.com"), "member email should update");
        check(s.listMembers().size() == 1, "one member should exist");
        s.deleteMember(m.getId());
        check(s.listMembers().isEmpty(), "member list should be empty after delete");
    }

    static void deleteMemberWithActiveLoan() throws Exception {
        LibraryService s = newService(tempDir());
        int book = s.addBook("Book", "Author", "Cat", 2000, 1).getId();
        int member = s.addMember("Omar", "omar@example.com", "").getId();
        s.borrow(book, member, 7);
        expectError(() -> s.deleteMember(member), "still has borrowed books");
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

    static void borrowNonexistentEntities() throws Exception {
        LibraryService s = newService(tempDir());
        int book = s.addBook("Title", "Author", "Cat", 2000, 1).getId();
        int member = s.addMember("Sara", "", "").getId();
        expectError(() -> s.borrow(999, member, 7), "Book not found");
        expectError(() -> s.borrow(book, 999, 7), "Member not found");
    }

    static void loansScopedPerMember() throws Exception {
        LibraryService s = newService(tempDir());
        int book = s.addBook("Title", "Author", "Cat", 2000, 2).getId();
        int m1 = s.addMember("M1", "", "").getId();
        int m2 = s.addMember("M2", "", "").getId();
        s.borrow(book, m1, 7);
        s.borrow(book, m2, 7);
        check(s.listLoans().size() == 2, "all loans should contain both entries");
        check(s.listLoansForMember(m1).size() == 1, "m1 should only see own loan");
        check(s.listLoansForMember(m2).size() == 1, "m2 should only see own loan");
    }

    static void overdueLoansDetectedAndCounted() throws Exception {
        Path dir = tempDir();
        BookRepository books = new BookRepository(dir.resolve("books.tsv"));
        MemberRepository members = new MemberRepository(dir.resolve("members.tsv"));
        LoanRepository loans = new LoanRepository(dir.resolve("loans.tsv"));
        books.load(); members.load(); loans.load();
        LibraryService s = new LibraryService(books, members, loans);

        int bookId = s.addBook("Overdue Book", "Author", "Cat", 2000, 1).getId();
        int memberId = s.addMember("Late Reader", "", "").getId();
        Loan overdue = loans.save(new Loan(
                loans.nextId(), bookId, memberId,
                LocalDate.now().minusDays(20), LocalDate.now().minusDays(5), null));

        check(overdue.isOverdue(), "loan past due date should be overdue");
        check(overdue.getStatus().equals("overdue"), "status should be overdue");
        check(s.stats().get("overdue") == 1, "dashboard stats should count overdue loan");

        Loan returned = s.returnBook(overdue.getId());
        check(!returned.isOverdue(), "returned loan should no longer be overdue");
        check(returned.getStatus().equals("returned"), "status should be returned");
        check(s.stats().get("overdue") == 0, "overdue count should drop to 0 after return");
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
