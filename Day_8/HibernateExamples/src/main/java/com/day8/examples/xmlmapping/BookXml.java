package com.day8.examples.xmlmapping;

/**
 * Plain POJO mapped via {@code BookXml.hbm.xml} (no JPA annotations)
 * to demonstrate Section 3: XML Mapping (.hbm.xml – older style).
 */
public class BookXml {

    private int id;
    private String title;
    private String author;
    private double price;

    public BookXml() {
    }

    public BookXml(String title, String author, double price) {
        this.title = title;
        this.author = author;
        this.price = price;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    @Override
    public String toString() {
        return "BookXml{id=" + id + ", title='" + title + "', author='" + author + "', price=" + price + "}";
    }
}
