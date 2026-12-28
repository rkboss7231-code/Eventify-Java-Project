package com.eventify.service;

import java.util.List;

import com.eventify.dao.EventDAO;
import com.eventify.exception.DatabaseException;
import com.eventify.exception.ValidationException;
import com.eventify.model.Event;

public class EventService {

    private final EventDAO dao;

    public EventService(EventDAO dao) {
        this.dao = dao;
    }

    /** Used by the desktop GUI (local demo, no login role available). */
    public int createEvent(Event event) throws DatabaseException, ValidationException {
        validate(event);
        return dao.save(event);
    }

    /**
     * Used by the web API. Only organizer and admin roles may create events.
     * NOTE: the role comes from the request body because this college project
     * has no session/token system yet — this is a basic role check for the
     * demo, not real authentication. See README "Known limitations".
     */
    public int createEvent(Event event, String requesterRole)
            throws DatabaseException, ValidationException {
        String role = requesterRole == null ? "" : requesterRole.trim().toLowerCase();
        if (!role.equals("organizer") && !role.equals("admin")) {
            throw new ValidationException("Only organizers and admins can create events.");
        }
        validate(event);
        return dao.save(event);
    }

    private void validate(Event e) throws ValidationException {
        if (e.getTitle() == null || e.getTitle().isBlank()) {
            throw new ValidationException("Event title is required.");
        }
        if (e.getCategory() == null || e.getCategory().isBlank()) {
            throw new ValidationException("Event category is required.");
        }
        if (e.getDate() == null || e.getDate().isBlank()) {
            throw new ValidationException("Event date is required.");
        }
        if (e.getTime() == null || e.getTime().isBlank()) {
            throw new ValidationException("Event time is required.");
        }
        if (e.getVenue() == null || e.getVenue().isBlank()) {
            throw new ValidationException("Event venue is required.");
        }
        if (e.getPrice() < 0) {
            throw new ValidationException("Ticket price cannot be negative.");
        }
        if (e.getOrganizerId() <= 0) {
            throw new ValidationException("A valid organizer id is required.");
        }
        if (e.getCapacity() <= 0) {
            throw new ValidationException("Event capacity must be at least 1.");
        }
    }

    public List<Event> getEvents() throws DatabaseException {
        return dao.findAll();
    }

    public List<Event> getEventsByCategory(String category) throws DatabaseException {
        return dao.findByCategory(category);
    }

    public List<Event> getEventsByOrganizer(int organizerId) throws DatabaseException {
        return dao.findByOrganizer(organizerId);
    }

    /**
     * Admin-only event approval. Same documented limitation as createEvent:
     * the role comes from the request because there is no session system yet.
     */
    public void updateStatus(int eventId, String status, String requesterRole)
            throws DatabaseException, ValidationException {
        if (requesterRole == null || !requesterRole.trim().equalsIgnoreCase("admin")) {
            throw new ValidationException("Only admins can approve or reject events.");
        }
        String normalized = status == null ? "" : status.trim().toLowerCase();
        if (!normalized.equals("approved") && !normalized.equals("rejected")) {
            throw new ValidationException("Status must be 'approved' or 'rejected'.");
        }
        if (dao.findById(eventId) == null) {
            throw new ValidationException("Event not found.");
        }
        dao.updateStatus(eventId, normalized);
    }

    public void approve(int id) throws DatabaseException {
        dao.updateStatus(id, "approved");
    }

    public void reject(int id) throws DatabaseException {
        dao.updateStatus(id, "rejected");
    }
}
