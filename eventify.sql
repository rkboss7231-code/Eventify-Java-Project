CREATE DATABASE IF NOT EXISTS eventify;
USE eventify;
CREATE TABLE IF NOT EXISTS users (id INT PRIMARY KEY AUTO_INCREMENT,name VARCHAR(100) NOT NULL,email VARCHAR(150) NOT NULL UNIQUE,password VARCHAR(255) NOT NULL,role VARCHAR(30) NOT NULL DEFAULT 'attendee');
CREATE TABLE IF NOT EXISTS events (id INT PRIMARY KEY AUTO_INCREMENT,title VARCHAR(200) NOT NULL,category VARCHAR(50) NOT NULL,event_date VARCHAR(30) NOT NULL,event_time VARCHAR(30) NOT NULL,venue VARCHAR(200) NOT NULL,price DECIMAL(10,2) NOT NULL,organizer_id INT NOT NULL,status VARCHAR(30) NOT NULL DEFAULT 'pending',FOREIGN KEY (organizer_id) REFERENCES users(id));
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
