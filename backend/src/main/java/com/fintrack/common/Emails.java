package com.fintrack.common;

import java.util.Locale;

public final class Emails {

    private Emails() {
    }

    /** Emails are stored trimmed and in lower case so "Ana@Mail.com" and "ana@mail.com" are the same account. */
    public static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
