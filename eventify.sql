-- Eventify database setup (MySQL 8 / TiDB Cloud compatible)
CREATE DATABASE IF NOT EXISTS eventify;
USE eventify;

CREATE TABLE IF NOT EXISTS users (
    id INT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(30) NOT NULL DEFAULT 'attendee'
);

CREATE TABLE IF NOT EXISTS events (
    id INT PRIMARY KEY AUTO_INCREMENT,
    title VARCHAR(200) NOT NULL,
    category VARCHAR(50) NOT NULL,
    event_date VARCHAR(30) NOT NULL,
    event_time VARCHAR(30) NOT NULL,
    venue VARCHAR(200) NOT NULL,
    price DECIMAL(10,2) NOT NULL,
    organizer_id INT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'pending',
    capacity INT NOT NULL DEFAULT 100,
    FOREIGN KEY (organizer_id) REFERENCES users(id)
);

-- If your events table already exists from an older version, run this once:
-- ALTER TABLE events ADD COLUMN capacity INT NOT NULL DEFAULT 100;

-- Demo users (classroom only). Their passwords start as plain text here and
-- are automatically upgraded to a PBKDF2 hash on first successful login.
INSERT INTO users(name,email,password,role) VALUES ('Admin User','admin@eventify.com','admin123','admin') ON DUPLICATE KEY UPDATE email=email;
INSERT INTO users(name,email,password,role) VALUES ('Demo Organizer','organizer@eventify.com','org123','organizer') ON DUPLICATE KEY UPDATE email=email;
INSERT INTO users(name,email,password,role) VALUES ('Demo Attendee','attendee@eventify.com','att123','attendee') ON DUPLICATE KEY UPDATE email=email;

-- Event booking/registration records (college project scope; no real payment gateway)
CREATE TABLE IF NOT EXISTS registrations (
    id INT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL,
    event_id INT NOT NULL,
    registration_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(30) NOT NULL DEFAULT 'confirmed',
    UNIQUE KEY uq_user_event (user_id, event_id),
    CONSTRAINT fk_registration_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_registration_event FOREIGN KEY (event_id) REFERENCES events(id)
);

-- Sample approved events so the website has real, bookable events from the
-- database (safe to re-run: each insert is skipped if the title exists).
INSERT INTO events(title,category,event_date,event_time,venue,price,organizer_id,status,capacity)
SELECT 'AI & Machine Learning Summit','Technology','2026-09-20','10:00 AM','Delhi Convention Center',499,
       (SELECT id FROM users WHERE email='organizer@eventify.com'),'approved',100
WHERE NOT EXISTS (SELECT 1 FROM events WHERE title='AI & Machine Learning Summit');

INSERT INTO events(title,category,event_date,event_time,venue,price,organizer_id,status,capacity)
SELECT 'Startup & Business Meetup','Business','2026-09-25','11:00 AM','Business Hub, Delhi',299,
       (SELECT id FROM users WHERE email='organizer@eventify.com'),'approved',100
WHERE NOT EXISTS (SELECT 1 FROM events WHERE title='Startup & Business Meetup');

INSERT INTO events(title,category,event_date,event_time,venue,price,organizer_id,status,capacity)
SELECT 'Music Night 2026','Music','2026-09-28','7:00 PM','City Auditorium',799,
       (SELECT id FROM users WHERE email='organizer@eventify.com'),'approved',200
WHERE NOT EXISTS (SELECT 1 FROM events WHERE title='Music Night 2026');

INSERT INTO events(title,category,event_date,event_time,venue,price,organizer_id,status,capacity)
SELECT 'Future Education Conference','Education','2026-10-02','9:30 AM','University Hall',199,
       (SELECT id FROM users WHERE email='organizer@eventify.com'),'approved',150
WHERE NOT EXISTS (SELECT 1 FROM events WHERE title='Future Education Conference');

INSERT INTO events(title,category,event_date,event_time,venue,price,organizer_id,status,capacity)
SELECT 'Web Development Workshop','Technology','2026-10-08','10:00 AM','Tech Campus',399,
       (SELECT id FROM users WHERE email='organizer@eventify.com'),'approved',60
WHERE NOT EXISTS (SELECT 1 FROM events WHERE title='Web Development Workshop');

INSERT INTO events(title,category,event_date,event_time,venue,price,organizer_id,status,capacity)
SELECT 'Entrepreneurship Summit','Business','2026-10-15','12:00 PM','Grand Hotel',599,
       (SELECT id FROM users WHERE email='organizer@eventify.com'),'approved',120
WHERE NOT EXISTS (SELECT 1 FROM events WHERE title='Entrepreneurship Summit');
