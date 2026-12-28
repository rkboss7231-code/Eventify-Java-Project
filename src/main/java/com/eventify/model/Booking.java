package com.eventify.model;

/** A confirmed event registration (one row of the registrations table). */
public class Booking {
    private int id;
    private int userId;
    private int eventId;
    private String status;
    private String registrationDate;
    private String eventTitle;
    private String eventDate;

    public Booking(int id, int userId, int eventId, String status, String registrationDate) {
        this.id = id;
        this.userId = userId;
        this.eventId = eventId;
        this.status = status;
        this.registrationDate = registrationDate;
    }

    public int getId() { return id; }
    public int getUserId() { return userId; }
    public int getEventId() { return eventId; }
    public String getStatus() { return status; }
    public String getRegistrationDate() { return registrationDate; }
    public String getEventTitle() { return eventTitle; }
    public void setEventTitle(String eventTitle) { this.eventTitle = eventTitle; }
    public String getEventDate() { return eventDate; }
    public void setEventDate(String eventDate) { this.eventDate = eventDate; }
}
