package service;

import model.Book;
import model.Loan;
import model.Member;
import repository.BookRepository;
import repository.LoanRepository;
import repository.MemberRepository;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/** All business rules of the library live here. */
public class LibraryService {
    public static final int MAX_ACTIVE_LOANS_PER_MEMBER = 5;

    private final BookRepository books;
    private final MemberRepository members;
    private final LoanRepository loans;

    public LibraryService(BookRepository books, MemberRepository members, LoanRepository loans) {
        this.books = books;
        this.members = members;
        this.loans = loans;
    }

    // ---------- Books ----------

    public synchronized List<Book> searchBooks(String query) {
        String q = clean(query).toLowerCase();
        return books.findAll().stream()
                .filter(b -> q.isEmpty()
                        || b.getTitle().toLowerCase().contains(q)
                        || b.getAuthor().toLowerCase().contains(q)
                        || b.getCategory().toLowerCase().contains(q))
                .sorted(Comparator.comparing(b -> b.getTitle().toLowerCase()))
                .collect(Collectors.toList());
    }

    public synchronized Book getBook(int id) {
        return books.findById(id).orElseThrow(() -> ApiException.notFound("Book not found"));
    }

    public synchronized Optional<Book> findBook(int id) { return books.findById(id); }

    public synchronized Book addBook(String title, String author, String category, int year, int copies) {
        validateBook(title, author, year, copies);
        return books.save(new Book(books.nextId(), clean(title), clean(author), clean(category), year, copies));
    }

    public synchronized Book updateBook(int id, String title, String author, String category, int year, int copies) {
        Book book = getBook(id);
        validateBook(title, author, year, copies);
        int borrowed = activeLoansForBook(id);
        if (copies < borrowed) {
            throw ApiException.badRequest("Copies can't be lower than the " + borrowed + " currently borrowed");
        }
        book.setTitle(clean(title));
        book.setAuthor(clean(author));
        book.setCategory(clean(category));
        book.setYear(year);
        book.setCopies(copies);
        return books.save(book);
    }

    public synchronized void deleteBook(int id) {
        getBook(id);
        if (activeLoansForBook(id) > 0) {
            throw ApiException.badRequest("This book is currently borrowed. Return it before deleting.");
        }
        books.delete(id);
    }

    public synchronized int availableCopies(Book book) {
        return book.getCopies() - activeLoansForBook(book.getId());
    }

    // ---------- Members ----------

    public synchronized List<Member> listMembers() {
        return members.findAll().stream()
                .sorted(Comparator.comparing(m -> m.getName().toLowerCase()))
                .collect(Collectors.toList());
    }

    public synchronized Member getMember(int id) {
        return members.findById(id).orElseThrow(() -> ApiException.notFound("Member not found"));
    }

    public synchronized Optional<Member> findMember(int id) { return members.findById(id); }

    public synchronized Member addMember(String name, String email, String phone) {
        validateMember(name, email);
        return members.save(new Member(members.nextId(), clean(name), clean(email), clean(phone)));
    }

    public synchronized Member updateMember(int id, String name, String email, String phone) {
        Member member = getMember(id);
        validateMember(name, email);
        member.setName(clean(name));
        member.setEmail(clean(email));
        member.setPhone(clean(phone));
        return members.save(member);
    }

    public synchronized void deleteMember(int id) {
        getMember(id);
        if (activeLoansForMember(id) > 0) {
            throw ApiException.badRequest("This member still has borrowed books. Return them first.");
        }
        members.delete(id);
    }

    public synchronized int activeLoansForMember(int memberId) {
        return (int) loans.findAll().stream().filter(l -> l.getMemberId() == memberId && !l.isReturned()).count();
    }

    // ---------- Loans ----------

    public synchronized List<Loan> listLoans() {
        return loans.findAll().stream()
                .sorted(Comparator.comparingInt(Loan::getId).reversed())
                .collect(Collectors.toList());
    }

    public synchronized List<Loan> listLoansForMember(int memberId) {
        return listLoans().stream().filter(l -> l.getMemberId() == memberId).collect(Collectors.toList());
    }

    public synchronized Optional<Loan> findLoan(int id) { return loans.findById(id); }

    public synchronized Loan borrow(int bookId, int memberId, int days) {
        Book book = getBook(bookId);
        getMember(memberId);
        if (days < 1 || days > 60) throw ApiException.badRequest("Loan period must be between 1 and 60 days");
        if (availableCopies(book) <= 0) throw ApiException.badRequest("No copies of this book are available");
        if (activeLoansForMember(memberId) >= MAX_ACTIVE_LOANS_PER_MEMBER) {
            throw ApiException.badRequest("This member already has " + MAX_ACTIVE_LOANS_PER_MEMBER + " books borrowed");
        }
        LocalDate today = LocalDate.now();
        return loans.save(new Loan(loans.nextId(), bookId, memberId, today, today.plusDays(days), null));
    }

    public synchronized Loan returnBook(int loanId) {
        Loan loan = loans.findById(loanId).orElseThrow(() -> ApiException.notFound("Loan not found"));
        if (loan.isReturned()) throw ApiException.badRequest("This book was already returned");
        loan.setReturnDate(LocalDate.now());
        return loans.save(loan);
    }

    // ---------- Dashboard ----------

    public synchronized Map<String, Integer> stats() {
        Map<String, Integer> s = new LinkedHashMap<>();
        List<Book> allBooks = books.findAll();
        List<Loan> allLoans = loans.findAll();
        int copies = allBooks.stream().mapToInt(Book::getCopies).sum();
        int active = (int) allLoans.stream().filter(l -> !l.isReturned()).count();
        s.put("titles", allBooks.size());
        s.put("copies", copies);
        s.put("available", copies - active);
        s.put("members", members.findAll().size());
        s.put("activeLoans", active);
        s.put("returnedLoans", (int) allLoans.stream().filter(Loan::isReturned).count());
        s.put("overdue", (int) allLoans.stream().filter(Loan::isOverdue).count());
        return s;
    }

    // ---------- Helpers ----------

    private int activeLoansForBook(int bookId) {
        return (int) loans.findAll().stream().filter(l -> l.getBookId() == bookId && !l.isReturned()).count();
    }

    private void validateBook(String title, String author, int year, int copies) {
        if (clean(title).isEmpty()) throw ApiException.badRequest("Title is required");
        if (clean(author).isEmpty()) throw ApiException.badRequest("Author is required");
        if (year != 0 && (year < 1000 || year > LocalDate.now().getYear() + 1)) {
            throw ApiException.badRequest("Enter a valid publication year");
        }
        if (copies < 1 || copies > 999) throw ApiException.badRequest("Copies must be between 1 and 999");
    }

    private void validateMember(String name, String email) {
        if (clean(name).isEmpty()) throw ApiException.badRequest("Name is required");
        String e = clean(email);
        if (!e.isEmpty() && !e.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw ApiException.badRequest("Enter a valid email address");
        }
    }

    private static String clean(String s) { return s == null ? "" : s.trim(); }

    /** Adds a few sample records so the app doesn't look empty on its very first run. */
    public synchronized void seedSampleData() {
        addBook("The Pragmatic Programmer", "Andrew Hunt, David Thomas", "Programming", 1999, 3);
        addBook("Clean Code", "Robert C. Martin", "Programming", 2008, 2);
        addBook("Introduction to Algorithms", "Thomas H. Cormen", "Computer Science", 1990, 2);
        addBook("Digital Design", "M. Morris Mano", "Engineering", 1984, 4);
        addBook("Calculus: Early Transcendentals", "James Stewart", "Mathematics", 1987, 3);
        addBook("The Hobbit", "J.R.R. Tolkien", "Fiction", 1937, 2);
        addMember("Sara Ahmed", "sara.ahmed@example.com", "01012345678");
        addMember("Omar Hassan", "omar.hassan@example.com", "01198765432");
    }
}