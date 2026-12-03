package com.example.eventmanager;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.regex.Pattern;

/** Format checks for the data typed by the user. */
public final class Validators {

    private static final Pattern DATE_PATTERN = Pattern.compile("\\d{2}/\\d{2}/\\d{4}");
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "[A-Za-z0-9._%+\\-]+@[A-Za-z0-9\\-]+(\\.[A-Za-z0-9\\-]+)*\\.[A-Za-z]{2,}");
    private static final Pattern PHONE_SEPARATORS = Pattern.compile("[\\s.\\-()]");
    private static final Pattern PHONE_PATTERN = Pattern.compile("\\+?\\d{10}");
    private static final Pattern TIME_PATTERN = Pattern.compile("([01]\\d|2[0-3]):[0-5]\\d");

    private Validators() { }

    /** True for a real calendar date in DD/MM/YYYY (31/02/2026 is rejected). */
    public static boolean isValidDate(String s) {
        if (!DATE_PATTERN.matcher(s).matches()) return false;
        SimpleDateFormat format = new SimpleDateFormat("dd/MM/yyyy", Locale.US);
        format.setLenient(false);
        try {
            format.parse(s);
            return true;
        } catch (ParseException e) {
            return false;
        }
    }

    public static boolean isValidEmail(String s) {
        return EMAIL_PATTERN.matcher(s).matches();
    }

    /** 10 digits with an optional leading +; spaces, dots, dashes and brackets are ignored. */
    public static boolean isValidPhone(String s) {
        String digits = PHONE_SEPARATORS.matcher(s).replaceAll("");
        return PHONE_PATTERN.matcher(digits).matches();
    }

    /** 24-hour time HH:mm. */
    public static boolean isValidTime(String s) {
        return TIME_PATTERN.matcher(s).matches();
    }
}
