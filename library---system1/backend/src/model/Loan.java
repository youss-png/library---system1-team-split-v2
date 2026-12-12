// FILE:  backend/src/model/Loan.java
// OWNER: Member 3 (Members and Loans: backend + Loans page)
// WHAT IT DOES:
//   The Loan class: book, member, loan date, due date, return date, plus isReturned / isOverdue / status.

package model;

import java.time.LocalDate;

public class Loan {
    private final int id;
    private final int bookId;
    private final int memberId;
    private final LocalDate loanDate;
    private final LocalDate dueDate;
    private LocalDate returnDate; // null while the book is still out

    public Loan(int id, int bookId, int memberId, LocalDate loanDate, LocalDate dueDate, LocalDate returnDate) {
        this.id = id;
        this.bookId = bookId;
        this.memberId = memberId;
        this.loanDate = loanDate;
        this.dueDate = dueDate;
        this.returnDate = returnDate;
    }

    public int getId() { return id; }
    public int getBookId() { return bookId; }
    public int getMemberId() { return memberId; }
    public LocalDate getLoanDate() { return loanDate; }
    public LocalDate getDueDate() { return dueDate; }
    public LocalDate getReturnDate() { return returnDate; }
    public void setReturnDate(LocalDate returnDate) { this.returnDate = returnDate; }

    public boolean isReturned() { return returnDate != null; }

    public boolean isOverdue() { return !isReturned() && dueDate.isBefore(LocalDate.now()); }

    public String getStatus() {
        if (isReturned()) return "returned";
        return isOverdue() ? "overdue" : "active";
    }
}
