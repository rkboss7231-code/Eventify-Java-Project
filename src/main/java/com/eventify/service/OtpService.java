package com.eventify.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.eventify.exception.ValidationException;
import com.eventify.mail.MailException;
import com.eventify.mail.MailSender;
import com.eventify.security.EmailValidator;

/**
 * Email OTP verification for registration.
 *
 * A 6-digit code is emailed to the address; the account is created only
 * after the correct code comes back. A fake address never receives the
 * code, so it can never finish registering.
 *
 * Rules: code valid for 10 minutes, max 5 wrong attempts, a new code can
 * be requested only after 60 seconds. Codes are stored hashed, never plain.
 */
public class OtpService {

    static final Duration CODE_LIFETIME = Duration.ofMinutes(10);
    static final Duration RESEND_COOLDOWN = Duration.ofSeconds(60);
    static final int MAX_ATTEMPTS = 5;

    private record Pending(String codeHash, Instant expiresAt, Instant sentAt, int attempts) {
    }

    private final MailSender mailSender;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Pending> pending = new ConcurrentHashMap<>();

    public OtpService(MailSender mailSender) {
        this(mailSender, Clock.systemUTC());
    }

    OtpService(MailSender mailSender, Clock clock) {
        this.mailSender = mailSender;
        this.clock = clock;
    }

    /** Generates a code and emails it. Throws with a user-facing message. */
    public void sendCode(String email) throws ValidationException {
        String normalized = EmailValidator.normalize(email);
        Instant now = clock.instant();
        Pending existing = pending.get(normalized);
        if (existing != null && existing.sentAt().plus(RESEND_COOLDOWN).isAfter(now)) {
            long wait = Duration.between(now, existing.sentAt().plus(RESEND_COOLDOWN)).toSeconds() + 1;
            throw new ValidationException(
                    "OTP already sent. Please wait " + wait + " seconds before requesting again.");
        }
        String code = String.format("%06d", random.nextInt(1_000_000));
        try {
            mailSender.send(normalized, "Your Eventify verification code",
                    "Welcome to Eventify!\n\n"
                    + "Your verification code is: " + code + "\n\n"
                    + "This code is valid for 10 minutes. "
                    + "If you did not request it, ignore this email.\n");
        } catch (MailException e) {
            throw new ValidationException(
                    "Could not send OTP to this email. Please check the address and try again.");
        }
        pending.put(normalized, new Pending(hash(normalized, code),
                now.plus(CODE_LIFETIME), now, 0));
    }

    /** True only for the correct, unexpired code; consumes it on success. */
    public boolean verify(String email, String code) {
        String normalized = EmailValidator.normalize(email);
        Pending entry = pending.get(normalized);
        if (entry == null || code == null) {
            return false;
        }
        if (entry.expiresAt().isBefore(clock.instant()) || entry.attempts() >= MAX_ATTEMPTS) {
            pending.remove(normalized);
            return false;
        }
        boolean matches = MessageDigest.isEqual(
                entry.codeHash().getBytes(StandardCharsets.UTF_8),
                hash(normalized, code.trim()).getBytes(StandardCharsets.UTF_8));
        if (matches) {
            pending.remove(normalized);
            return true;
        }
        pending.put(normalized, new Pending(entry.codeHash(), entry.expiresAt(),
                entry.sentAt(), entry.attempts() + 1));
        return false;
    }

    private String hash(String email, String code) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(
                    digest.digest((email + ":" + code).getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
