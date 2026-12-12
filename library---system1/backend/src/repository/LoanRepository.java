// FILE:  backend/src/repository/LoanRepository.java
// OWNER: Member 3 (Members and Loans: backend + Loans page)
// WHAT IT DOES:
//   Repository for loans (loans.tsv), including dates.

package repository;

import model.Loan;

import java.nio.file.Path;
import java.time.LocalDate;

public class LoanRepository extends BaseRepository<Loan> {
    public LoanRepository(Path file) { super(file); }

    @Override protected int idOf(Loan l) { return l.getId(); }

    @Override protected String[] toRow(Loan l) {
        return new String[]{String.valueOf(l.getId()), String.valueOf(l.getBookId()), String.valueOf(l.getMemberId()),
                l.getLoanDate().toString(), l.getDueDate().toString(),
                l.getReturnDate() == null ? "" : l.getReturnDate().toString()};
    }

    @Override protected Loan fromRow(String[] r) {
        LocalDate returned = r[5].isEmpty() ? null : LocalDate.parse(r[5]);
        return new Loan(Integer.parseInt(r[0]), Integer.parseInt(r[1]), Integer.parseInt(r[2]),
                LocalDate.parse(r[3]), LocalDate.parse(r[4]), returned);
    }
}
