package com.eventify.dao.mysql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import com.eventify.dao.BookingDAO;
import com.eventify.exception.DatabaseException;
import com.eventify.exception.ValidationException;
import com.eventify.model.Booking;

public class MySQLBookingDAO implements BookingDAO {

    @Override
    public boolean exists(int userId, int eventId) throws DatabaseException {
        String sql = "SELECT id FROM registrations WHERE user_id=? AND event_id=?";
        try (Connection c = MySQLConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, userId);
            p.setInt(2, eventId);
            try (ResultSet r = p.executeQuery()) {
                return r.next();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not check booking.", e);
        }
    }

    @Override
    public int countByEvent(int eventId) throws DatabaseException {
        String sql = "SELECT COUNT(*) FROM registrations WHERE event_id=? AND status='confirmed'";
        try (Connection c = MySQLConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, eventId);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? r.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not count bookings.", e);
        }
    }

    @Override
    public Booking save(int userId, int eventId) throws DatabaseException, ValidationException {
        String sql = "INSERT INTO registrations(user_id,event_id,status) VALUES(?,?,'confirmed')";
        try (Connection c = MySQLConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            p.setInt(1, userId);
            p.setInt(2, eventId);
            p.executeUpdate();
            int id = 0;
            try (ResultSet r = p.getGeneratedKeys()) {
                if (r.next()) {
                    id = r.getInt(1);
                }
            }
            return new Booking(id, userId, eventId, "confirmed", null);
        } catch (SQLException e) {
            // SQLState 23000 = integrity constraint violation (unique key or foreign key).
            if ("23000".equals(e.getSQLState())) {
                throw new ValidationException("You have already booked this event.");
            }
            throw new DatabaseException("Could not save booking.", e);
        }
    }

    @Override
    public List<Booking> findByUser(int userId) throws DatabaseException {
        String sql = "SELECT r.id,r.user_id,r.event_id,r.status,r.registration_date,"
                + " e.title AS event_title, e.event_date AS event_date"
                + " FROM registrations r JOIN events e ON e.id = r.event_id"
                + " WHERE r.user_id=? ORDER BY r.id DESC";
        List<Booking> list = new ArrayList<>();
        try (Connection c = MySQLConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, userId);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    list.add(new Booking(
                            r.getInt("id"),
                            r.getInt("user_id"),
                            r.getInt("event_id"),
                            r.getString("status"),
                            String.valueOf(r.getTimestamp("registration_date"))));
                    Booking last = list.get(list.size() - 1);
                    last.setEventTitle(r.getString("event_title"));
                    last.setEventDate(r.getString("event_date"));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Could not load bookings.", e);
        }
    }
}
