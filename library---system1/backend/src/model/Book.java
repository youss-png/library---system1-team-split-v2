package model;

public class Book {
    private final int id;
    private String title;
    private String author;
    private String category;
    private int year;
    private int copies;

    public Book(int id, String title, String author, String category, int year, int copies) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.category = category;
        this.year = year;
        this.copies = copies;
    }

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getAuthor() { return author; }
    public String getCategory() { return category; }
    public int getYear() { return year; }
    public int getCopies() { return copies; }

    public void setTitle(String title) { this.title = title; }
    public void setAuthor(String author) { this.author = author; }
    public void setCategory(String category) { this.category = category; }
    public void setYear(int year) { this.year = year; }
    public void setCopies(int copies) { this.copies = copies; }
}
