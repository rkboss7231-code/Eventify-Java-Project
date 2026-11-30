EVENTIFY – JAVA GUI + JAVA WEB PROJECT
=======================================

PROJECT CONTENTS
- Java Swing desktop interface: com.eventify.gui.EventifyGUI
- Java Servlet web API: com.eventify.web.ApiServlet
- MySQL database access using JDBC and DAO classes
- HTML, CSS and JavaScript web interface
- Maven WAR project (Java 17, Jakarta Servlet API)

REQUIREMENTS
1. JDK 17 or newer
2. Apache Maven 3.8+
3. MySQL 8+
4. Apache Tomcat 10.1+ (Jakarta Servlet compatible)
5. IDE such as IntelliJ IDEA, Eclipse or VS Code

DATABASE SETUP
1. Start MySQL.
2. Open MySQL Workbench.
3. Open eventify.sql and execute the complete script.
4. The script creates the eventify database and initial demo users.
5. It also creates the registrations table for booking records.

DATABASE CONFIGURATION
The database password is not stored in the Java source.
Set these environment variables before running:

Windows PowerShell:
  $env:EVENTIFY_DB_URL="jdbc:mysql://localhost:3306/eventify?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true"
  $env:EVENTIFY_DB_USER="root"
  $env:EVENTIFY_DB_PASSWORD="YOUR_MYSQL_PASSWORD"

Use your own local MySQL password. Do not commit real passwords to GitHub.
If a real password was previously committed, change it in MySQL and remove it
from repository history as appropriate.

BUILD THE WEB APPLICATION
1. Open a terminal in the project root (the folder containing pom.xml).
2. Run: mvn clean package
3. The WAR should be generated at: target/eventify.war
4. Copy eventify.war into Tomcat's webapps folder.
5. Start Tomcat.
6. Open: http://localhost:8080/eventify/

API ENDPOINTS CURRENTLY IMPLEMENTED
- GET  /eventify/             server status response
- GET  /eventify/users        list users (demo/admin functionality; restrict before deployment)
- GET  /eventify/events       list events
- GET  /eventify/events?category=Technology
- POST /eventify/login       JSON: {"email":"...","password":"..."}
- POST /eventify/register    JSON: {"name":"...","email":"...","password":"...","role":"attendee"}

RUN THE JAVA SWING GUI
1. Configure the same database environment variables.
2. Build the project with Maven so dependencies are downloaded.
3. Run com.eventify.gui.EventifyGUI from your IDE.
4. Use the GUI buttons to register, login, list users, list events, create events
   and demonstrate the thread/notification example.

DEMO USERS CREATED BY eventify.sql
- admin@eventify.com / admin123
- organizer@eventify.com / org123
- attendee@eventify.com / att123

These are classroom demonstration credentials only. Change/remove them before
any public or production deployment. Password hashing, role authorization,
sessions, CSRF protection and payment gateway integration are not yet complete.

REVIEW 2 DEMONSTRATION CHECKLIST
1. Show the Maven project structure and explain model, DAO, service, GUI and web packages.
2. Show eventify.sql and explain users, events and registrations.
3. Demonstrate MySQL connection through JDBC.
4. Run Swing GUI and demonstrate registration/login/list events/create event.
5. Deploy the WAR to Tomcat and show the web page.
6. Demonstrate the login and registration API using the website.
7. Explain that the current ticket purchase, event create UI, messages and some dashboard
   actions are prototype interactions unless backed by the listed API/database operations.
8. Show screenshots and test results. Never claim a feature is database-backed unless tested.

IMPORTANT PROJECT LIMITATIONS TO FINISH NEXT
- Persist event bookings from the web page and add a booking API/database method.
- Connect web event creation to POST /events and implement validation/authorization.
- Add secure password hashing and authenticated sessions/tokens.
- Add role-based authorization for admin/organizer operations.
- Implement actual GUI update/delete and registration management if required by rubric.
- Add automated unit/integration tests.
