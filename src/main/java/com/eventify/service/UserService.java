package com.eventify.service;

import java.util.List;

import com.eventify.dao.UserDAO;
import com.eventify.exception.DatabaseException;
import com.eventify.exception.InvalidLoginException;
import com.eventify.exception.ValidationException;
import com.eventify.model.Admin;
import com.eventify.model.Attendee;
import com.eventify.model.Organizer;
import com.eventify.model.User;
import com.eventify.security.EmailValidator;
import com.eventify.security.PasswordHasher;

public class UserService {

    private final UserDAO dao;
    private final EmailValidator.DomainChecker domainChecker;

    public UserService(UserDAO dao) {
        this(dao, EmailValidator::domainCanReceiveMail);
    }

    public UserService(UserDAO dao, EmailValidator.DomainChecker domainChecker) {
        this.dao = dao;
        this.domainChecker = domainChecker;
    }

    public User login(String email, String password)
            throws DatabaseException, InvalidLoginException {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            throw new InvalidLoginException("Email and password are required.");
        }
        if (!EmailValidator.hasValidFormat(email)) {
            throw new InvalidLoginException("Please enter a valid email address.");
        }
        User user = dao.findByEmail(EmailValidator.normalize(email));
        if (user == null) {
            throw new InvalidLoginException("Invalid email or password.");
        }

        String stored = user.getPassword();
        if (PasswordHasher.isHashed(stored)) {
            if (!PasswordHasher.verify(password, stored)) {
                throw new InvalidLoginException("Invalid email or password.");
            }
        } else {
            // Legacy plain-text value (the seeded demo users). Accept it once,
            // then transparently upgrade the row to a PBKDF2 hash so the
            // plain-text password does not stay in the database.
            if (!PasswordHasher.legacyMatches(password, stored)) {
                throw new InvalidLoginException("Invalid email or password.");
            }
            dao.updatePassword(user.getId(), PasswordHasher.hash(password));
        }
        return user;
    }

    public User register(String name, String email, String password, String role)
            throws DatabaseException, ValidationException {
        if (name == null || name.isBlank()
                || email == null || email.isBlank()
                || password == null || password.isBlank()) {
            throw new ValidationException("Please fill all required fields.");
        }
        if (!EmailValidator.isValid(email, domainChecker)) {
            throw new ValidationException(
                    "Please enter a real, valid email address. "
                    + "Fake or temporary emails are not allowed.");
        }
        if (password.length() < 6) {
            throw new ValidationException("Password must be at least 6 characters.");
        }
        if (dao.emailExists(EmailValidator.normalize(email))) {
            throw new ValidationException("Email already registered.");
        }

        // Only attendee/organizer can self-register. An "admin" role sent by
        // the client is downgraded to attendee; admins are created in the DB.
        String safeRole = role == null ? "attendee" : role.trim().toLowerCase();
        String hashed = PasswordHasher.hash(password);
        User user = switch (safeRole) {
            case "organizer" -> new Organizer(0, name.trim(), EmailValidator.normalize(email), hashed);
            default -> new Attendee(0, name.trim(), EmailValidator.normalize(email), hashed);
        };
        user.setId(dao.save(user));
        return user;
    }

    /** Used before sending an OTP so registered emails are told early. */
    public void ensureEmailCanRegister(String email)
            throws DatabaseException, ValidationException {
        if (!EmailValidator.isValid(email, domainChecker)) {
            throw new ValidationException(
                    "Please enter a real, valid email address. "
                    + "Fake or temporary emails are not allowed.");
        }
        if (dao.emailExists(EmailValidator.normalize(email))) {
            throw new ValidationException("Email already registered. Please log in.");
        }
    }

    public List<User> getAllUsers() throws DatabaseException {
        return dao.findAll();
    }
}
