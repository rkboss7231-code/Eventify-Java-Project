package com.eventify.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EmailValidatorTest {

    @Test
    void acceptsRealEmailFormats() {
        assertTrue(EmailValidator.hasValidFormat("raushan.kumar@gmail.com"));
        assertTrue(EmailValidator.hasValidFormat("admin@eventify.com"));
        assertTrue(EmailValidator.hasValidFormat("first+tag@sub.domain.co.in"));
    }

    @Test
    void rejectsFakeAndMalformedEmails() {
        assertFalse(EmailValidator.hasValidFormat("rahul@fake"));
        assertFalse(EmailValidator.hasValidFormat("rahul@@gmail.com"));
        assertFalse(EmailValidator.hasValidFormat("rahul@gmail"));
        assertFalse(EmailValidator.hasValidFormat("@gmail.com"));
        assertFalse(EmailValidator.hasValidFormat("rahul..kumar@gmail.com"));
        assertFalse(EmailValidator.hasValidFormat("rahul@gmail.c"));
        assertFalse(EmailValidator.hasValidFormat("not-an-email"));
        assertFalse(EmailValidator.hasValidFormat(""));
        assertFalse(EmailValidator.hasValidFormat(null));
    }

    @Test
    void rejectsDisposableEmailDomains() {
        assertFalse(EmailValidator.hasValidFormat("someone@mailinator.com"));
        assertFalse(EmailValidator.hasValidFormat("someone@yopmail.com"));
    }

    @Test
    void rejectsDomainsThatCannotReceiveMail() {
        assertFalse(EmailValidator.isValid("rahul@fakemail12345.com", domain -> false));
        assertTrue(EmailValidator.isValid("rahul@gmail.com", domain -> true));
    }
}
