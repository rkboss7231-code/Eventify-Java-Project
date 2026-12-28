package com.eventify.dao.mysql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import com.eventify.dao.EventDAO;
import com.eventify.exception.DatabaseException;
import com.eventify.model.Event;

public class MySQLEventDAO implements EventDAO {

    private static final String SELECT_WITH_BOOKINGS =
            "SELECT e.*, COUNT(r.id) AS booked_count FROM events e"
            + " LEFT JOIN registrations r ON r.event_id = e.id AND r.status = 'confirmed'";

    @Override
    public int save(Event e) throws DatabaseException {
        String sql = "INSERT INTO events(title,category,event_date,event_time,venue,price,organizer_id,status,capacity)"
                + " VALUES(?,?,?,?,?,?,?,?,?)";
        try (Connection c = MySQLConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            p.setString(1, e.getTitle());
            p.setString(2, e.getCategory());
            p.setString(3, e.getDate());
            p.setString(4, e.getTime());
            p.setString(5, e.getVenue());
            p.setDouble(6, e.getPrice());
            p.setInt(7, e.getOrganizerId());
            p.setString(8, e.getStatus());
            p.setInt(9, e.getCapacity());
            p.executeUpdate();
            try (ResultSet r = p.getGeneratedKeys()) {
                return r.next() ? r.getInt(1) : 0;
            }
        } catch (SQLException x) {
            throw new DatabaseException("Could not save event.", x);
        }
    }

    @Override
    public List<Event> findAll() throws DatabaseException {
        return find(SELECT_WITH_BOOKINGS + " GROUP BY e.id ORDER BY e.id DESC", null);
    }

    @Override
    public List<Event> findByCategory(String category) throws DatabaseException {
        return find(SELECT_WITH_BOOKINGS + " WHERE e.category=? GROUP BY e.id ORDER BY e.id DESC", category);
    }

    @Override
    public Event findById(int eventId) throws DatabaseException {
        List<Event> list = find(SELECT_WITH_BOOKINGS + " WHERE e.id=? GROUP BY e.id", eventId);
        return list.isEmpty() ? null : list.get(0);
    }

    private List<Event> find(String sql, Object param) throws DatabaseException {
        List<Event> list = new ArrayList<>();
        try (Connection c = MySQLConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            if (param instanceof String s) {
                p.setString(1, s);
            } else if (param instanceof Integer i) {
                p.setInt(1, i);
            }
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    list.add(new Event(
                            r.getInt("id"),
                            r.getString("title"),
                            r.getString("category"),
                            r.getString("event_date"),
                            r.getString("event_time"),
                            r.getString("venue"),
                            r.getDouble("price"),
                            r.getInt("organizer_id"),
                            r.getString("status"),
                            r.getInt("capacity")));
                    list.get(list.size() - 1).setBookedCount(r.getInt("booked_count"));
                }
            }
            return list;
        } catch (SQLException x) {
            throw new DatabaseException("Could not load events.", x);
        }
    }

    @Override
    public List<Event> findByOrganizer(int organizerId) throws DatabaseException {
        return find(SELECT_WITH_BOOKINGS + " WHERE e.organizer_id=? GROUP BY e.id ORDER BY e.id DESC", organizerId);
    }

    @Override
    public void updateStatus(int id, String status) throws DatabaseException {
        try (Connection c = MySQLConnection.getConnection();
             PreparedStatement p = c.prepareStatement("UPDATE events SET status=? WHERE id=?")) {
            p.setString(1, status);
            p.setInt(2, id);
            p.executeUpdate();
        } catch (SQLException x) {
            throw new DatabaseException("Could not update event status.", x);
        }
    }
}
