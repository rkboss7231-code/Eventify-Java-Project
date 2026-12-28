package com.eventify.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.eventify.exception.ValidationException;
import com.eventify.model.Booking;
import com.eventify.model.Event;

class BookingServiceTest {

    private Event event(int id, String status, int capacity) {
        return new Event(id, "Tech Summit", "Technology", "2026-09-20", "10:00 AM",
                "Delhi", 499, 2, status, capacity);
    }

    @Test
    void bookingSucceedsForAvailableEvent() throws Exception {
        FakeDaos.FakeEventDAO events = new FakeDaos.FakeEventDAO();
        events.byId.put(1, event(1, "approved", 100));
        BookingService service = new BookingService(new FakeDaos.FakeBookingDAO(), events);

        Booking booking = service.book(3, 1);

        assertEquals("confirmed", booking.getStatus());
        assertEquals(1, booking.getEventId());
    }

    @Test
    void duplicateBookingIsRejected() throws Exception {
        FakeDaos.FakeEventDAO events = new FakeDaos.FakeEventDAO();
        events.byId.put(1, event(1, "approved", 100));
        BookingService service = new BookingService(new FakeDaos.FakeBookingDAO(), events);
        service.book(3, 1);

        assertThrows(ValidationException.class, () -> service.book(3, 1));
    }

    @Test
    void soldOutEventIsRejected() throws Exception {
        FakeDaos.FakeEventDAO events = new FakeDaos.FakeEventDAO();
        events.byId.put(1, event(1, "approved", 1));
        BookingService service = new BookingService(new FakeDaos.FakeBookingDAO(), events);
        service.book(3, 1);

        assertThrows(ValidationException.class, () -> service.book(4, 1));
    }

    @Test
    void missingOrRejectedEventIsRejected() {
        FakeDaos.FakeEventDAO events = new FakeDaos.FakeEventDAO();
        events.byId.put(2, event(2, "rejected", 100));
        BookingService service = new BookingService(new FakeDaos.FakeBookingDAO(), events);

        assertThrows(ValidationException.class, () -> service.book(3, 999));
        assertThrows(ValidationException.class, () -> service.book(3, 2));
        assertThrows(ValidationException.class, () -> service.book(0, 2));
    }
}
