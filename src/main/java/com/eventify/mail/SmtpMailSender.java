package com.eventify.mail;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

/**
 * Minimal SMTP-over-TLS mail sender using only the JDK (no extra library).
 *
 * Configuration comes from environment variables, never from code:
 *   EVENTIFY_SMTP_USER      sender email, e.g. yourname@gmail.com
 *   EVENTIFY_SMTP_PASSWORD  Gmail App Password (16 characters, no spaces)
 *   EVENTIFY_SMTP_HOST      optional, default smtp.gmail.com
 *   EVENTIFY_SMTP_PORT      optional, default 465 (implicit TLS)
 */
public class SmtpMailSender implements MailSender {

    private final String host;
    private final int port;
    private final String user;
    private final String password;

    public SmtpMailSender() {
        this.host = envOrDefault("EVENTIFY_SMTP_HOST", "smtp.gmail.com");
        this.port = parsePort(System.getenv("EVENTIFY_SMTP_PORT"));
        this.user = System.getenv("EVENTIFY_SMTP_USER");
        this.password = System.getenv("EVENTIFY_SMTP_PASSWORD");
    }

    SmtpMailSender(String host, int port, String user, String password) {
        this.host = host;
        this.port = port;
        this.user = user;
        this.password = password;
    }

    public boolean isConfigured() {
        return user != null && !user.isBlank()
                && password != null && !password.isBlank();
    }

    @Override
    public void send(String to, String subject, String body) throws MailException {
        if (!isConfigured()) {
            throw new MailException("Email service is not configured on the server. "
                    + "Set EVENTIFY_SMTP_USER and EVENTIFY_SMTP_PASSWORD.");
        }
        try (SSLSocket socket = (SSLSocket) SSLSocketFactory.getDefault()
                .createSocket(host, port)) {
            socket.setSoTimeout(15_000);
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter out = new PrintWriter(new OutputStreamWriter(
                    socket.getOutputStream(), StandardCharsets.UTF_8), true);

            expect(in, 220);
            command(out, in, "EHLO eventify", 250);
            command(out, in, "AUTH LOGIN", 334);
            command(out, in, base64(user.trim()), 334);
            command(out, in, base64(password.replace(" ", "")), 235);
            command(out, in, "MAIL FROM:<" + user.trim() + ">", 250);
            command(out, in, "RCPT TO:<" + to + ">", 250);
            command(out, in, "DATA", 354);

            out.println("From: Eventify <" + user.trim() + ">");
            out.println("To: <" + to + ">");
            out.println("Subject: " + subject);
            out.println("MIME-Version: 1.0");
            out.println("Content-Type: text/plain; charset=UTF-8");
            out.println();
            for (String line : body.split("\n")) {
                // Dot-stuffing: a line starting with '.' must be doubled.
                out.println(line.startsWith(".") ? "." + line : line);
            }
            out.println(".");
            out.flush();
            expect(in, 250);
            command(out, in, "QUIT", 221);
        } catch (IOException e) {
            throw new MailException("Could not send email: " + e.getMessage(), e);
        }
    }

    private void command(PrintWriter out, BufferedReader in, String command, int expected)
            throws IOException, MailException {
        out.println(command);
        out.flush();
        expect(in, expected);
    }

    /** Reads a (possibly multi-line) SMTP reply and checks its status code. */
    private void expect(BufferedReader in, int expected) throws IOException, MailException {
        String line = in.readLine();
        if (line == null) {
            throw new MailException("Mail server closed the connection.");
        }
        int code = parseCode(line);
        while (line.length() > 3 && line.charAt(3) == '-') {
            line = in.readLine();
            if (line == null) {
                throw new MailException("Mail server closed the connection.");
            }
        }
        if (code != expected) {
            throw new MailException("Mail server said: " + line);
        }
    }

    private int parseCode(String line) throws MailException {
        try {
            return Integer.parseInt(line.substring(0, 3));
        } catch (RuntimeException e) {
            throw new MailException("Unexpected mail server reply: " + line);
        }
    }

    private String base64(String value) {
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String envOrDefault(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private static int parsePort(String value) {
        try {
            return value == null ? 465 : Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return 465;
        }
    }
}
