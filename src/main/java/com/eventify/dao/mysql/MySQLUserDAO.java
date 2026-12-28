package com.eventify.dao.mysql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import com.eventify.dao.UserDAO;
import com.eventify.exception.DatabaseException;
import com.eventify.model.Admin;
import com.eventify.model.Attendee;
import com.eventify.model.Organizer;
import com.eventify.model.User;

public class MySQLUserDAO implements UserDAO {

    @Override
    public User findByEmail(String email) throws DatabaseException {

        String sql = "SELECT id, name, email, password, role FROM users WHERE email=?";

        try (Connection c = MySQLConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {

            p.setString(1, email);

            try (ResultSet r = p.executeQuery()) {
                if (r.next()) {
                    return createUser(r);
                }
                return null;
            }

        } catch (SQLException e) {
            throw new DatabaseException("Could not load user.", e);
        }
    }

    @Override
    public void updatePassword(int userId, String storedPassword) throws DatabaseException {

        String sql = "UPDATE users SET password=? WHERE id=?";

        try (Connection c = MySQLConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {

            p.setString(1, storedPassword);
            p.setInt(2, userId);
            p.executeUpdate();

        } catch (SQLException e) {
            throw new DatabaseException("Could not update password.", e);
        }
    }

    @Override
    public boolean emailExists(String email) throws DatabaseException {

        String sql = "SELECT id FROM users WHERE email=?";

        try (Connection c = MySQLConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {

            p.setString(1, email);

            try (ResultSet r = p.executeQuery()) {
                return r.next();
            }

        } catch (SQLException e) {
            System.err.println("EMAIL CHECK DATABASE ERROR:");
            e.printStackTrace();
            throw new DatabaseException("Could not check email.", e);
        }
    }

    @Override
    public int save(User u) throws DatabaseException {

        String sql = "INSERT INTO users(name,email,password,role) VALUES(?,?,?,?)";

        try (Connection c = MySQLConnection.getConnection();
             PreparedStatement p = c.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            p.setString(1, u.getName());
            p.setString(2, u.getEmail());
            p.setString(3, u.getPassword());
            p.setString(4, u.getRole());

            p.executeUpdate();

            try (ResultSet r = p.getGeneratedKeys()) {
                return r.next() ? r.getInt(1) : 0;
            }

        } catch (SQLException e) {
            System.err.println("SAVE USER DATABASE ERROR:");
            e.printStackTrace();
            throw new DatabaseException("Could not save user.", e);
        }
    }

    @Override
    public List<User> findAll() throws DatabaseException {

        List<User> list = new ArrayList<>();

        String sql = "SELECT id, name, email, password, role FROM users ORDER BY id DESC";

        try (Connection c = MySQLConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql);
             ResultSet r = p.executeQuery()) {

            while (r.next()) {
                list.add(createUser(r));
            }

            return list;

        } catch (SQLException e) {
            System.err.println("LOAD USERS DATABASE ERROR:");
            e.printStackTrace();
            throw new DatabaseException("Could not load users.", e);
        }
    }

    private User createUser(ResultSet r) throws SQLException {

        int id = r.getInt("id");
        String name = r.getString("name");
        String email = r.getString("email");
        String password = r.getString("password");
        String role = r.getString("role");

        String roleValue = role == null ? "attendee" : role.toLowerCase();

        return switch (roleValue) {
            case "admin" -> new Admin(id, name, email, password);
            case "organizer" -> new Organizer(id, name, email, password);
            default -> new Attendee(id, name, email, password);
        };
    }
}