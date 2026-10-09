EVENTIFY JAVA PROJECT

1. Install JDK 17+, MySQL, Maven and Apache Tomcat 10.1+.
2. Run eventify.sql in MySQL Workbench.
3. Open src/main/java/com/eventify/dao/mysql/MySQLConnection.java and set your MySQL password.
4. Run: mvn clean package
5. Copy target/eventify.war to Tomcat/webapps and start Tomcat.
6. Web API base URL: http://localhost:8080/eventify
7. Existing script.js login URL should be http://localhost:8080/eventify/login
8. Existing script.js register URL should be http://localhost:8080/eventify/register
9. Run com.eventify.gui.EventifyGUI to demonstrate the Java Swing GUI.
10. Demo login: admin@eventify.com / admin123

The project demonstrates OOP, inheritance, polymorphism, interfaces, custom exceptions,
collections/generics, multithreading, synchronization, DAO classes, JDBC, Servlets and Swing GUI.
Passwords are intentionally simple for a college demo; production systems should hash passwords.
