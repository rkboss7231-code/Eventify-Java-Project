package com.eventify.security;

import java.util.Hashtable;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import javax.naming.NamingException;
import javax.naming.directory.Attributes;
import javax.naming.directory.DirContext;
import javax.naming.directory.InitialDirContext;

/**
 * Validates that an email address is real enough to register with:
 *
 * 1. Strict format (proper local part, domain labels and a real TLD).
 * 2. Not a known disposable / throwaway email domain.
 * 3. The domain actually accepts mail (it publishes MX records, or at
 *    least an A record). A made-up domain such as
 *    "rahul@fakemail12345.com" is rejected here.
 *
 * Note: this proves the domain can receive mail, not that the mailbox
 * belongs to the person registering. Proving ownership needs a
 * verification code/link sent by email, which requires an SMTP account.
 */
public final class EmailValidator {

    /** Checks whether a domain can receive mail. Injectable for tests. */
    @FunctionalInterface
    public interface DomainChecker {
        boolean canReceiveMail(String domain);
    }

    private static final Pattern FORMAT = Pattern.compile(
            "^[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+"
            + "(\\.[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+)*"
            + "@[A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?"
            + "(\\.[A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?)+$");

    private static final Set<String> DISPOSABLE_DOMAINS = Set.of(
            "mailinator.com", "tempmail.com", "temp-mail.org", "10minutemail.com",
            "guerrillamail.com", "yopmail.com", "throwawaymail.com",
            "getnada.com", "sharklasers.com", "maildrop.cc", "fakeinbox.com",
            "dispostable.com", "trashmail.com", "mohmal.com", "emailondeck.com");

    private EmailValidator() {
    }

    /** Normalizes an email for storage/lookup: trimmed and lower-cased. */
    public static String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    /** Format + disposable-domain check only (no DNS lookup). */
    public static boolean hasValidFormat(String email) {
        if (email == null) {
            return false;
        }
        String value = normalize(email);
        if (value.length() < 6 || value.length() > 254 || !FORMAT.matcher(value).matches()) {
            return false;
        }
        String domain = value.substring(value.indexOf('@') + 1);
        String tld = domain.substring(domain.lastIndexOf('.') + 1);
        if (tld.length() < 2 || !tld.chars().allMatch(Character::isLetter)) {
            return false;
        }
        String local = value.substring(0, value.indexOf('@'));
        return local.length() <= 64 && !DISPOSABLE_DOMAINS.contains(domain);
    }

    /** Full check used at registration: format plus a real mail domain. */
    public static boolean isValid(String email, DomainChecker checker) {
        if (!hasValidFormat(email)) {
            return false;
        }
        String domain = normalize(email);
        domain = domain.substring(domain.indexOf('@') + 1);
        return checker.canReceiveMail(domain);
    }

    public static boolean isValid(String email) {
        return isValid(email, EmailValidator::domainCanReceiveMail);
    }

    /**
     * DNS check: the domain must publish MX records (mail servers), or at
     * least an A record (RFC 5321 implicit MX). If DNS itself cannot be
     * reached we allow the address rather than blocking real users because
     * of a network problem; a definitive "no such domain / no mail
     * records" answer rejects it.
     */
    public static boolean domainCanReceiveMail(String domain) {
        try {
            Hashtable<String, String> env = new Hashtable<>();
            env.put("java.naming.factory.initial", "com.sun.jndi.dns.DnsContextFactory");
            env.put("com.sun.jndi.dns.timeout.initial", "3000");
            env.put("com.sun.jndi.dns.timeout.retries", "1");
            DirContext ctx = new InitialDirContext(env);
            try {
                Attributes mx = ctx.getAttributes(domain, new String[] { "MX" });
                if (mx.get("MX") != null && mx.get("MX").size() > 0) {
                    // A single "0 ." record is a null MX: domain accepts no mail.
                    String value = String.valueOf(mx.get("MX").get(0)).trim();
                    return !value.equals("0 .") && !value.endsWith(" .");
                }
                Attributes a = ctx.getAttributes(domain, new String[] { "A" });
                return a.get("A") != null && a.get("A").size() > 0;
            } finally {
                ctx.close();
            }
        } catch (NamingException e) {
            String message = String.valueOf(e.getMessage()).toLowerCase(Locale.ROOT);
            if (message.contains("dns name not found")
                    || message.contains("no such name")
                    || message.contains("nxdomain")) {
                return false;
            }
            return true; // DNS unreachable: do not block genuine users.
        }
    }
}
