
package server;

import model.Book;
import model.Loan;
import model.Member;
import model.User;
import service.LibraryService;
import util.Json;

import java.util.Map;
import java.util.stream.Collectors;
import java.util.List;

/** Turns model objects into the JSON the frontend expects. */
public final class JsonViews {
    private JsonViews() {}

    public static String book(Book b, LibraryService service) {
        return "{\"id\":" + b.getId()
                + ",\"title\":" + Json.str(b.getTitle())
                + ",\"author\":" + Json.str(b.getAuthor())
                + ",\"category\":" + Json.str(b.getCategory())
                + ",\"year\":" + b.getYear()
                + ",\"copies\":" + b.getCopies()
                + ",\"available\":" + service.availableCopies(b) + "}";
    }

    public static String books(List<Book> list, LibraryService service) {
        return Json.array(list.stream().map(b -> book(b, service)).collect(Collectors.toList()));
    }

    public static String member(Member m, LibraryService service) {
        return "{\"id\":" + m.getId()
                + ",\"name\":" + Json.str(m.getName())
                + ",\"email\":" + Json.str(m.getEmail())
                + ",\"phone\":" + Json.str(m.getPhone())
                + ",\"activeLoans\":" + service.activeLoansForMember(m.getId()) + "}";
    }

    public static String members(List<Member> list, LibraryService service) {
        return Json.array(list.stream().map(m -> member(m, service)).collect(Collectors.toList()));
    }

    public static String loan(Loan l, LibraryService service) {
        String bookTitle = service.findBook(l.getBookId()).map(Book::getTitle).orElse("(deleted book)");
        String memberName = service.findMember(l.getMemberId()).map(Member::getName).orElse("(deleted member)");
        return "{\"id\":" + l.getId()
                + ",\"bookId\":" + l.getBookId()
                + ",\"bookTitle\":" + Json.str(bookTitle)
                + ",\"memberId\":" + l.getMemberId()
                + ",\"memberName\":" + Json.str(memberName)
                + ",\"loanDate\":" + Json.str(l.getLoanDate().toString())
                + ",\"dueDate\":" + Json.str(l.getDueDate().toString())
                + ",\"returnDate\":" + Json.str(l.getReturnDate() == null ? null : l.getReturnDate().toString())
                + ",\"status\":" + Json.str(l.getStatus()) + "}";
    }

    public static String loans(List<Loan> list, LibraryService service) {
        return Json.array(list.stream().map(l -> loan(l, service)).collect(Collectors.toList()));
    }

    public static String user(User u, LibraryService service) {
        String name = u.isAdmin() ? "Administrator"
                : service.findMember(u.getMemberId()).map(Member::getName).orElse(u.getUsername());
        return "{\"id\":" + u.getId()
                + ",\"username\":" + Json.str(u.getUsername())
                + ",\"name\":" + Json.str(name)
                + ",\"role\":" + Json.str(u.getRole().name())
                + ",\"memberId\":" + u.getMemberId() + "}";
    }

    public static String stats(Map<String, Integer> stats) {
        return "{" + stats.entrySet().stream()
                .map(e -> Json.str(e.getKey()) + ":" + e.getValue())
                .collect(Collectors.joining(",")) + "}";
    }
}