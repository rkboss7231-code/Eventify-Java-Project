package com.eventify.dao;

import java.util.List;

import com.eventify.exception.DatabaseException;
import com.eventify.model.Event;

public interface EventDAO {
    int save(Event event) throws DatabaseException;
    List<Event> findAll() throws DatabaseException;
    List<Event> findByCategory(String category) throws DatabaseException;
    /** Returns the event, or null if no event has this id. */
    Event findById(int eventId) throws DatabaseException;
    List<Event> findByOrganizer(int organizerId) throws DatabaseException;
    void updateStatus(int eventId, String status) throws DatabaseException;
}
