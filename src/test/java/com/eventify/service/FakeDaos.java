package com.eventify.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.eventify.dao.BookingDAO;
import com.eventify.dao.EventDAO;
import com.eventify.dao.UserDAO;
import com.eventify.exception.ValidationException;
import com.eventify.model.Booking;
import com.eventify.model.Event;
import com.eventify.model.User;

/** In-memory DAO fakes so service tests run without a live MySQL. */
final class FakeDaos {

    private FakeDaos() {
    }

    static class FakeUserDAO implements UserDAO {
        final Map<String, User> byEmail = new HashMap<>();
        String lastUpdatedPassword;
        private int nextId = 100;

        @Override public User findByEmail(String email) { return byEmail.get(email); }
        @Override public boolean emailExists(String email) { return byEmail.containsKey(email); }
        @Override public int save(User user) {
            int id = nextId++;
            user.setId(id);
            byEmail.put(user.getEmail(), user);
            return id;
        }
        @Override public List<User> findAll() { return new ArrayList<>(byEmail.values()); }
        @Override public void updatePassword(int userId, String storedPassword) {
            lastUpdatedPassword = storedPassword;
        }
    }

    static class FakeEventDAO implements EventDAO {
        final Map<Integer, Event> byId = new HashMap<>();
        private int nextId = 100;

        @Override public int save(Event event) {
            int id = nextId++;
            byId.put(id, event);
            return id;
        }
        @Override public List<Event> findAll() { return new ArrayList<>(byId.values()); }
        @Override public List<Event> findByCategory(String category) {
            return byId.values().stream().filter(e -> e.getCategory().equals(category)).toList();
        }
        @Override public Event findById(int eventId) { return byId.get(eventId); }
        @Override public List<Event> findByOrganizer(int organizerId) {
            return byId.values().stream().filter(e -> e.getOrganizerId() == organizerId).toList();
        }
        @Override public void updateStatus(int eventId, String status) { }
    }

    static class FakeBookingDAO implements BookingDAO {
        final List<Booking> bookings = new ArrayList<>();
        private int nextId = 1;

        @Override public boolean exists(int userId, int eventId) {
            return bookings.stream().anyMatch(b -> b.getUserId() == userId && b.getEventId() == eventId);
        }
        @Override public int countByEvent(int eventId) {
            return (int) bookings.stream().filter(b -> b.getEventId() == eventId).count();
        }
        @Override public Booking save(int userId, int eventId) throws ValidationException {
            if (exists(userId, eventId)) {
                throw new ValidationException("You have already booked this event.");
            }
            Booking booking = new Booking(nextId++, userId, eventId, "confirmed", null);
            bookings.add(booking);
            return booking;
        }
        @Override public List<Booking> findByUser(int userId) {
            return bookings.stream().filter(b -> b.getUserId() == userId).toList();
        }
    }
}
