package com.bookstore.model;

/**
 * Immutable domain model representing a book in the store catalogue.
 */
public final class Book {

    private final int id;
    private final String title;
    private final String author;
    private final double price;

    public Book(int id, String title, String author, double price) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.price = price;
    }

    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getAuthor() {
        return author;
    }

    public double getPrice() {
        return price;
    }
}
