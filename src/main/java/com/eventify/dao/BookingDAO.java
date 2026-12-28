package com.eventify.dao;

import java.util.List;

import com.eventify.exception.DatabaseException;
import com.eventify.exception.ValidationException;
import com.eventify.model.Booking;

public interface BookingDAO {
    boolean exists(int userId, int eventId) throws DatabaseException;
    int countByEvent(int eventId) throws DatabaseException;
    /**
     * Insert a confirmed booking and return it with its generated id.
     * Throws ValidationException if the unique (user_id, event_id) key is hit,
     * which covers the race where two requests book at the same moment.
     */
    Booking save(int userId, int eventId) throws DatabaseException, ValidationException;
    List<Booking> findByUser(int userId) throws DatabaseException;
}
