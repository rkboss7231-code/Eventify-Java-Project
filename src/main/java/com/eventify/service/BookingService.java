package com.eventify.service;

import java.util.List;

import com.eventify.dao.BookingDAO;
import com.eventify.dao.EventDAO;
import com.eventify.exception.DatabaseException;
import com.eventify.exception.ValidationException;
import com.eventify.model.Booking;
import com.eventify.model.Event;

/**
 * Ticket booking rules:
 *  - the event must exist and must not be rejected/cancelled,
 *  - one booking per user per event (also enforced by a unique DB key),
 *  - confirmed bookings must stay within the event capacity.
 * No payment gateway is involved (college project scope); a booking row
 * with status 'confirmed' is the ticket record.
 */
public class BookingService {

    private final BookingDAO bookings;
    private final EventDAO events;

    public BookingService(BookingDAO bookings, EventDAO events) {
        this.bookings = bookings;
        this.events = events;
    }

    public Booking book(int userId, int eventId)
            throws DatabaseException, ValidationException {
        if (userId <= 0) {
            throw new ValidationException("Please login before booking a ticket.");
        }
        if (eventId <= 0) {
            throw new ValidationException("A valid event id is required.");
        }

        Event event = events.findById(eventId);
        if (event == null) {
            throw new ValidationException("Event not found.");
        }
        String status = event.getStatus() == null ? "" : event.getStatus().toLowerCase();
        if (status.equals("rejected") || status.equals("cancelled")) {
            throw new ValidationException("This event is not open for booking.");
        }
        if (bookings.exists(userId, eventId)) {
            throw new ValidationException("You have already booked this event.");
        }
        if (bookings.countByEvent(eventId) >= event.getCapacity()) {
            throw new ValidationException("Sorry, this event is sold out.");
        }
        return bookings.save(userId, eventId);
    }

    public List<Booking> getBookingsForUser(int userId) throws DatabaseException {
        return bookings.findByUser(userId);
    }
}
