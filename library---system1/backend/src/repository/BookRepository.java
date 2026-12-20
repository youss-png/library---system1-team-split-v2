package repository;

import model.Book;

import java.nio.file.Path;

public class BookRepository extends BaseRepository<Book> {
    public BookRepository(Path file) { super(file); }

    @Override protected int idOf(Book b) { return b.getId(); }

    @Override protected String[] toRow(Book b) {
        return new String[]{String.valueOf(b.getId()), b.getTitle(), b.getAuthor(), b.getCategory(),
                String.valueOf(b.getYear()), String.valueOf(b.getCopies())};
    }

    @Override protected Book fromRow(String[] r) {
        return new Book(Integer.parseInt(r[0]), r[1], r[2], r[3], Integer.parseInt(r[4]), Integer.parseInt(r[5]));
    }
}