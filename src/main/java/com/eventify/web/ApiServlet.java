package com.eventify.web;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

import com.eventify.dao.mysql.MySQLBookingDAO;
import com.eventify.dao.mysql.MySQLEventDAO;
import com.eventify.dao.mysql.MySQLUserDAO;
import com.eventify.exception.DatabaseException;
import com.eventify.exception.InvalidLoginException;
import com.eventify.exception.ValidationException;
import com.eventify.model.Booking;
import com.eventify.model.Event;
import com.eventify.model.User;
import com.eventify.mail.SmtpMailSender;
import com.eventify.service.BookingService;
import com.eventify.service.EventService;
import com.eventify.service.OtpService;
import com.eventify.service.UserService;
import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * JSON API for the Eventify web frontend.
 *
 *   GET  /events                 list events (optional ?category=Technology)
 *   POST /events                 create event (organizer/admin role only)
 *   POST /bookings               book a ticket  {"userId":3,"eventId":1}
 *   GET  /bookings?userId=3      list a user's bookings
 *   POST /events/status          admin approve/reject {"eventId":1,"status":"approved","role":"admin"}
 *   GET  /events?organizerId=2   list one organizer's events
 *   POST /login                  {"email":"...","password":"..."}
 *   POST /register/send-otp      {"email":"..."}  emails a 6-digit code
 *   POST /register               {"name":"...","email":"...","password":"...","role":"attendee","otp":"123456"}
 *   GET  /users                  list users (demo/admin; never returns passwords)
 */
@WebServlet(urlPatterns = {"/login", "/register", "/register/send-otp", "/users", "/events", "/events/status", "/bookings"})
public class ApiServlet extends HttpServlet {

    private final MySQLEventDAO eventDao = new MySQLEventDAO();
    private final UserService users = new UserService(new MySQLUserDAO());
    private final EventService events = new EventService(eventDao);
    private final BookingService bookings = new BookingService(new MySQLBookingDAO(), eventDao);
    private final OtpService otp = new OtpService(new SmtpMailSender());
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest q, HttpServletResponse r) throws IOException {
        try {
            String path = q.getServletPath();
            switch (path) {
                case "/users" -> {
                    // Demo-level role check (no session system yet): the admin
                    // dashboard passes ?role=admin. Passwords are never returned.
                    if (!"admin".equalsIgnoreCase(q.getParameter("role"))) {
                        json(r, 403, Map.of("error", "Only admins can view the user list."));
                    } else {
                        json(r, 200, users.getAllUsers().stream().map(ApiServlet::publicUser).toList());
                    }
                }
                case "/events" -> {
                    String category = q.getParameter("category");
                    int organizerId = parseInt(q.getParameter("organizerId"), 0);
                    if (organizerId > 0) {
                        json(r, 200, events.getEventsByOrganizer(organizerId));
                    } else {
                        json(r, 200, category == null || category.isBlank()
                                ? events.getEvents()
                                : events.getEventsByCategory(category));
                    }
                }
                case "/bookings" -> {
                    int userId = parseInt(q.getParameter("userId"), 0);
                    if (userId <= 0) {
                        json(r, 400, Map.of("error", "userId query parameter is required."));
                    } else {
                        json(r, 200, bookings.getBookingsForUser(userId));
                    }
                }
                default -> json(r, 200, Map.of("message", "Eventify Java Server Running"));
            }
        } catch (DatabaseException e) {
            json(r, 500, Map.of("error", e.getMessage()));
        }
    }

    @Override
    protected void doPost(HttpServletRequest q, HttpServletResponse r) throws IOException {
        Map<String, Object> body;
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> parsed = gson.fromJson(q.getReader(), Map.class);
            body = parsed == null ? Map.of() : parsed;
        } catch (JsonSyntaxException e) {
            json(r, 400, Map.of("error", "Request body must be valid JSON."));
            return;
        }

        try {
            switch (q.getServletPath()) {
                case "/login" -> {
                    User u = users.login(str(body, "email"), str(body, "password"));
                    json(r, 200, Map.of("message", "Login successful", "user", publicUser(u)));
                }
                case "/register/send-otp" -> {
                    users.ensureEmailCanRegister(str(body, "email"));
                    otp.sendCode(str(body, "email"));
                    json(r, 200, Map.of("message",
                            "OTP sent to your email. It is valid for 10 minutes."));
                }
                case "/register" -> {
                    if (!otp.verify(str(body, "email"), str(body, "otp"))) {
                        throw new ValidationException(
                                "Invalid or expired OTP. Please request a new code.");
                    }
                    User u = users.register(str(body, "name"), str(body, "email"),
                            str(body, "password"), str(body, "role"));
                    json(r, 201, Map.of("message", "Account created successfully", "user", publicUser(u)));
                }
                case "/events" -> {
                    String role = str(body, "role");
                    // Admin-created events go live immediately; organizer events
                    // wait for admin approval (status 'pending').
                    String status = "admin".equalsIgnoreCase(role) ? "approved" : "pending";
                    Event event = new Event(
                            0,
                            str(body, "title"),
                            str(body, "category"),
                            str(body, "date"),
                            str(body, "time"),
                            str(body, "venue"),
                            dbl(body, "price"),
                            intVal(body, "organizerId"),
                            status,
                            intVal(body, "capacity") > 0 ? intVal(body, "capacity") : 100);
                    int id = events.createEvent(event, role);
                    json(r, 201, Map.of(
                            "message", "Event created successfully",
                            "event", Map.of("id", id, "title", event.getTitle(), "status", status)));
                }
                case "/events/status" -> {
                    events.updateStatus(intVal(body, "eventId"), str(body, "status"), str(body, "role"));
                    json(r, 200, Map.of("message", "Event status updated"));
                }
                case "/bookings" -> {
                    Booking booking = bookings.book(intVal(body, "userId"), intVal(body, "eventId"));
                    Map<String, Object> out = new LinkedHashMap<>();
                    out.put("message", "Ticket booked successfully");
                    out.put("booking", booking);
                    json(r, 201, out);
                }
                default -> json(r, 404, Map.of("error", "Endpoint not found"));
            }
        } catch (InvalidLoginException e) {
            json(r, 401, Map.of("error", e.getMessage()));
        } catch (ValidationException e) {
            json(r, 400, Map.of("error", e.getMessage()));
        } catch (DatabaseException e) {
            json(r, 500, Map.of("error", e.getMessage()));
        }
    }

    /** User JSON without the password/hash — never send credentials to the client. */
    private static Map<String, Object> publicUser(User u) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", u.getId());
        map.put("name", u.getName());
        map.put("email", u.getEmail());
        map.put("role", u.getRole());
        return map;
    }

    private void json(HttpServletResponse r, int status, Object body) throws IOException {
        r.setStatus(status);
        r.setContentType("application/json");
        r.setCharacterEncoding("UTF-8");
        r.getWriter().print(gson.toJson(body));
    }

    private static String str(Map<String, Object> body, String key) {
        Object v = body.get(key);
        return v == null ? null : String.valueOf(v);
    }

    private static int intVal(Map<String, Object> body, String key) {
        Object v = body.get(key);
        if (v instanceof Number n) {
            return n.intValue();
        }
        return parseInt(v == null ? null : String.valueOf(v), 0);
    }

    private static double dbl(Map<String, Object> body, String key) {
        Object v = body.get(key);
        if (v instanceof Number n) {
            return n.doubleValue();
        }
        try {
            return v == null ? 0 : Double.parseDouble(String.valueOf(v));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static int parseInt(String value, int fallback) {
        try {
            return value == null ? fallback : Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
