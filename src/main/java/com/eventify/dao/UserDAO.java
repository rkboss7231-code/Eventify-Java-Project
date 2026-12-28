package com.eventify.dao;

import java.util.List;

import com.eventify.exception.DatabaseException;
import com.eventify.model.User;

public interface UserDAO {
    /** Returns the user with this email (password field holds the stored hash), or null. */
    User findByEmail(String email) throws DatabaseException;
    boolean emailExists(String email) throws DatabaseException;
    int save(User user) throws DatabaseException;
    List<User> findAll() throws DatabaseException;
    /** Replace a user's stored password value (used to upgrade legacy plain text to a hash). */
    void updatePassword(int userId, String storedPassword) throws DatabaseException;
}
