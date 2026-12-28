package com.eventify.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import com.eventify.exception.ValidationException;
import com.eventify.mail.MailSender;

class OtpServiceTest {

    private final AtomicReference<String> lastBody = new AtomicReference<>();
    private final MailSender fakeMail = (to, subject, body) -> lastBody.set(body);

    private String codeFromMail() {
        Matcher matcher = Pattern.compile("(\\d{6})").matcher(lastBody.get());
        assertTrue(matcher.find());
        return matcher.group(1);
    }

    @Test
    void correctCodeVerifiesOnceOnly() throws Exception {
        OtpService otp = new OtpService(fakeMail);
        otp.sendCode("user@gmail.com");
        String code = codeFromMail();
        assertTrue(otp.verify("user@gmail.com", code));
        assertFalse(otp.verify("user@gmail.com", code));
    }

    @Test
    void wrongCodeIsRejectedAndAttemptsAreLimited() throws Exception {
        OtpService otp = new OtpService(fakeMail);
        otp.sendCode("user@gmail.com");
        String code = codeFromMail();
        String wrong = code.equals("000000") ? "111111" : "000000";
        for (int i = 0; i < 5; i++) {
            assertFalse(otp.verify("user@gmail.com", wrong));
        }
        // Even the right code no longer works after 5 wrong attempts.
        assertFalse(otp.verify("user@gmail.com", code));
    }

    @Test
    void resendIsBlockedForSixtySeconds() throws Exception {
        OtpService otp = new OtpService(fakeMail);
        otp.sendCode("user@gmail.com");
        assertThrows(ValidationException.class, () -> otp.sendCode("user@gmail.com"));
    }

    @Test
    void expiredCodeIsRejected() throws Exception {
        Instant start = Instant.parse("2026-12-28T00:00:00Z");
        MutableClock clock = new MutableClock(start);
        OtpService otp = new OtpService(fakeMail, clock);
        otp.sendCode("user@gmail.com");
        String code = codeFromMail();
        clock.set(start.plusSeconds(11 * 60));
        assertFalse(otp.verify("user@gmail.com", code));
    }

    @Test
    void codeForAnotherEmailDoesNotVerify() throws Exception {
        OtpService otp = new OtpService(fakeMail);
        otp.sendCode("user@gmail.com");
        assertFalse(otp.verify("other@gmail.com", codeFromMail()));
        assertEquals(6, codeFromMail().length());
    }

    private static final class MutableClock extends Clock {
        private Instant instant;

        MutableClock(Instant instant) {
            this.instant = instant;
        }

        void set(Instant instant) {
            this.instant = instant;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
