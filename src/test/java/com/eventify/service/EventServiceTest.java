package com.eventify.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.eventify.exception.ValidationException;
import com.eventify.model.Event;

class EventServiceTest {

    private Event validEvent() {
        return new Event(0, "Tech Summit", "Technology", "2026-09-20", "10:00 AM",
                "Delhi", 499, 2, "pending", 100);
    }

    @Test
    void organizerAndAdminCanCreateEvents() throws Exception {
        EventService service = new EventService(new FakeDaos.FakeEventDAO());
        assertTrue(service.createEvent(validEvent(), "organizer") > 0);
        assertTrue(service.createEvent(validEvent(), "admin") > 0);
    }

    @Test
    void attendeeCannotCreateEvents() {
        EventService service = new EventService(new FakeDaos.FakeEventDAO());
        assertThrows(ValidationException.class,
                () -> service.createEvent(validEvent(), "attendee"));
        assertThrows(ValidationException.class,
                () -> service.createEvent(validEvent(), null));
    }

    @Test
    void invalidEventDataIsRejected() {
        EventService service = new EventService(new FakeDaos.FakeEventDAO());
        Event noTitle = new Event(0, " ", "Technology", "2026-09-20", "10:00 AM",
                "Delhi", 499, 2, "pending", 100);
        Event negativePrice = new Event(0, "Tech Summit", "Technology", "2026-09-20",
                "10:00 AM", "Delhi", -1, 2, "pending", 100);

        assertThrows(ValidationException.class,
                () -> service.createEvent(noTitle, "organizer"));
        assertThrows(ValidationException.class,
                () -> service.createEvent(negativePrice, "organizer"));
    }
}
