package com.eventify.dao;
import com.eventify.exception.DatabaseException; import com.eventify.model.Event; import java.util.List;
public interface EventDAO { int save(Event event)throws DatabaseException; List<Event> findAll()throws DatabaseException; List<Event> findByCategory(String category)throws DatabaseException; void updateStatus(int eventId,String status)throws DatabaseException; }
