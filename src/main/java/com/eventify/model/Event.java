package com.eventify.model;

public class Event {
    private int id;
    private int organizerId;
    private int capacity;
    private int bookedCount;
    private String title;
    private String category;
    private String date;
    private String time;
    private String venue;
    private String status;
    private double price;

    public Event(int id, String title, String category, String date, String time,
                 String venue, double price, int organizerId, String status) {
        this(id, title, category, date, time, venue, price, organizerId, status, 100);
    }

    public Event(int id, String title, String category, String date, String time,
                 String venue, double price, int organizerId, String status, int capacity) {
        this.id = id;
        this.title = title;
        this.category = category;
        this.date = date;
        this.time = time;
        this.venue = venue;
        this.price = price;
        this.organizerId = organizerId;
        this.status = status;
        this.capacity = capacity;
    }

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getCategory() { return category; }
    public String getDate() { return date; }
    public String getTime() { return time; }
    public String getVenue() { return venue; }
    public double getPrice() { return price; }
    public int getOrganizerId() { return organizerId; }
    public String getStatus() { return status; }
    public int getCapacity() { return capacity; }
    public int getBookedCount() { return bookedCount; }
    public void setBookedCount(int bookedCount) { this.bookedCount = bookedCount; }
    public int getSeatsLeft() { return Math.max(0, capacity - bookedCount); }

    @Override
    public String toString() {
        return title + " | " + category + " | " + date + " | ₹" + price + " | " + status;
    }
}
