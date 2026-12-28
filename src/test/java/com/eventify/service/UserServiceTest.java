package com.eventify.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.eventify.exception.InvalidLoginException;
import com.eventify.exception.ValidationException;
import com.eventify.model.Attendee;
import com.eventify.model.User;
import com.eventify.security.PasswordHasher;

class UserServiceTest {

    @Test
    void registerStoresHashNotPlainText() throws Exception {
        FakeDaos.FakeUserDAO dao = new FakeDaos.FakeUserDAO();
        UserService service = new UserService(dao);

        User user = service.register("Test User", "test@gmail.com", "secret123", "attendee");

        assertTrue(PasswordHasher.isHashed(user.getPassword()));
        assertTrue(PasswordHasher.verify("secret123", user.getPassword()));
    }

    @Test
    void loginWorksWithHashedPassword() throws Exception {
        FakeDaos.FakeUserDAO dao = new FakeDaos.FakeUserDAO();
        UserService service = new UserService(dao);
        service.register("Test User", "test@gmail.com", "secret123", "attendee");

        User loggedIn = service.login("test@gmail.com", "secret123");
        assertEquals("test@gmail.com", loggedIn.getEmail());
        assertThrows(InvalidLoginException.class,
                () -> service.login("test@gmail.com", "wrong-password"));
    }

    @Test
    void legacyDemoPasswordLogsInAndIsUpgradedToHash() throws Exception {
        FakeDaos.FakeUserDAO dao = new FakeDaos.FakeUserDAO();
        dao.byEmail.put("attendee@eventify.com",
                new Attendee(3, "Demo Attendee", "attendee@eventify.com", "att123"));
        UserService service = new UserService(dao);

        User loggedIn = service.login("attendee@eventify.com", "att123");

        assertEquals(3, loggedIn.getId());
        assertNotNull(dao.lastUpdatedPassword);
        assertTrue(PasswordHasher.isHashed(dao.lastUpdatedPassword));
    }

    @Test
    void selfRegisteredAdminIsDowngradedToAttendee() throws Exception {
        FakeDaos.FakeUserDAO dao = new FakeDaos.FakeUserDAO();
        UserService service = new UserService(dao);

        User user = service.register("Sneaky", "sneaky@gmail.com", "secret123", "admin");

        assertEquals("attendee", user.getRole());
    }

    @Test
    void duplicateEmailIsRejected() throws Exception {
        FakeDaos.FakeUserDAO dao = new FakeDaos.FakeUserDAO();
        UserService service = new UserService(dao);
        service.register("One", "dup@gmail.com", "secret123", "attendee");

        assertThrows(ValidationException.class,
                () -> service.register("Two", "dup@gmail.com", "secret123", "attendee"));
    }
}
