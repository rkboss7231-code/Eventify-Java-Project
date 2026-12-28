package com.eventify.mail;

/** Sends a plain-text email. Implemented by SmtpMailSender in production. */
public interface MailSender {
    void send(String to, String subject, String body) throws MailException;
}
