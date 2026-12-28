package com.eventify.mail;

/** Raised when an email cannot be sent (missing SMTP settings, auth failure...). */
public class MailException extends Exception {
    public MailException(String message) {
        super(message);
    }

    public MailException(String message, Throwable cause) {
        super(message, cause);
    }
}
