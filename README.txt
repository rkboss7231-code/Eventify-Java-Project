EVENTIFY – JAVA GUI + JAVA WEB PROJECT
=======================================

PROJECT CONTENTS
- Java Swing desktop interface: com.eventify.gui.EventifyGUI
- Java Servlet web API: com.eventify.web.ApiServlet
- MySQL database access using JDBC and DAO classes
- HTML, CSS and JavaScript web interface (vanilla, no build step)
- Maven WAR project (Java 17, Jakarta Servlet API)
- JUnit 5 tests (src/test) — run with: mvn test
- Dockerfile + render.yaml + DEPLOY_FREE.md for free live deployment

REQUIREMENTS
1. JDK 17 or newer
2. Apache Maven 3.8+
3. MySQL 8+ (or TiDB Cloud Starter, see DEPLOY_FREE.md)
4. Apache Tomcat 10.1+ (Jakarta Servlet compatible)
5. IDE such as IntelliJ IDEA, Eclipse or VS Code

DATABASE SETUP
1. Start MySQL.
2. Open MySQL Workbench.
3. Open eventify.sql and execute the complete script.
4. The script creates the eventify database, demo users, sample approved
   events, and the registrations (bookings) table.
5. If your events table already existed before the capacity column was
   added, run once:  ALTER TABLE events ADD COLUMN capacity INT NOT NULL DEFAULT 100;

DATABASE CONFIGURATION
The database password is not stored in the Java source.
Set these environment variables before running:

Windows PowerShell:
  $env:EVENTIFY_DB_URL="jdbc:mysql://localhost:3306/eventify?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true"
  $env:EVENTIFY_DB_USER="root"
  $env:EVENTIFY_DB_PASSWORD="YOUR_MYSQL_PASSWORD"

For TiDB Cloud the URL must use port 4000 and TLS, e.g.
  jdbc:mysql://<host>:4000/eventify?sslMode=VERIFY_IDENTITY&enabledTLSProtocols=TLSv1.2,TLSv1.3
See DEPLOY_FREE.md for the full free deployment guide.

Use your own local MySQL password. Do not commit real passwords to GitHub.

BUILD THE WEB APPLICATION
1. Open a terminal in the project root (the folder containing pom.xml).
2. Run: mvn clean package        (this also runs the unit tests)
3. The WAR should be generated at: target/eventify.war
4. Copy eventify.war into Tomcat's webapps folder.
5. Start Tomcat.
6. Open: http://localhost:8080/eventify/

DEPLOY LIVE FOR FREE
Dockerfile builds the WAR and runs it on Tomcat 10.1 at the root path,
listening on the PORT environment variable. render.yaml is a Render
Blueprint. Step-by-step: DEPLOY_FREE.md (Render free + TiDB Cloud Starter).

API ENDPOINTS
All responses are JSON. Errors look like {"error":"message"} with a
proper HTTP status (400 validation, 401 login failed, 403 role check,
404 unknown endpoint, 500 database error).

- GET  /events                       list events with bookedCount/seatsLeft
- GET  /events?category=Technology   filter by category
- GET  /events?organizerId=2         list one organizer's events
- POST /events                       create event (organizer/admin only)
                                     JSON: {"title":"...","category":"Technology",
                                     "date":"2026-09-20","time":"10:00","venue":"...",
                                     "price":499,"capacity":100,"organizerId":2,
                                     "role":"organizer"}
                                     Organizer events start as 'pending';
                                     admin events start as 'approved'.
- POST /events/status                admin approve/reject
                                     JSON: {"eventId":1,"status":"approved","role":"admin"}
- POST /bookings                     book a ticket (saved in registrations)
                                     JSON: {"userId":3,"eventId":1}
                                     Validates: event exists, not rejected/cancelled,
                                     no duplicate booking, seats within capacity.
- GET  /bookings?userId=3            list a user's bookings (with event title/date)
- POST /login                        JSON: {"email":"...","password":"..."}
- POST /register                     JSON: {"name":"...","email":"...",
                                     "password":"...","role":"attendee"}
                                     Only attendee/organizer can self-register.
- GET  /users?role=admin             list users (admin role check;
                                     passwords/hashes are never returned)

PASSWORDS
New registrations are stored as salted PBKDF2 hashes
(format: pbkdf2$iterations$salt$hash, JDK built-in, no extra dependency).
The seeded demo users start as plain text in eventify.sql and are
automatically upgraded to a hash on their first successful login,
so the demo logins below keep working exactly as before.

DEMO USERS CREATED BY eventify.sql
- admin@eventify.com / admin123
- organizer@eventify.com / org123
- attendee@eventify.com / att123

These are classroom demonstration credentials only. Change/remove them
before sharing a live link publicly.

RUN THE JAVA SWING GUI
1. Configure the same database environment variables.
2. Build the project with Maven so dependencies are downloaded.
3. Run com.eventify.gui.EventifyGUI from your IDE.
4. Use the GUI buttons to register, login, list users, list events, create events
   and demonstrate the thread/notification example.

WEB UI — EVERYTHING IS DATABASE-BACKED
- Event list, search, category filter, seats-left: GET /events (events + registrations)
- Login / register / logout: POST /login, POST /register (users)
- Book ticket: POST /bookings (registrations, unique user+event, capacity check)
- Create event: POST /events (events; organizer/admin role check)
- Admin dashboard: GET /users?role=admin, GET /events, POST /events/status
- Organizer dashboard: GET /events?organizerId=<id> (booked counts + revenue)
- Attendee dashboard: GET /bookings?userId=<id>
There are no prototype/fake buttons left in the web UI. If the server or
database is unreachable, the page shows an error instead of fake data.

KNOWN LIMITATIONS (honest status)
- No session/token system yet: the role used for create-event/approve
  checks comes from the request, so it is a demo-level role check,
  not real authentication. Add sessions/JWT before real deployment.
- No payment gateway: a booking row is the ticket record.
- No CSRF protection, email verification, or password reset.
- GUI update/delete for events is not implemented.
