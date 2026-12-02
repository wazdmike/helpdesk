package br.com.helpdesk.utils;

import java.util.Locale;

public final class Sanitize {

    private Sanitize() {}

    public static String text(String input) {
        if (input == null) return "";
        return input.trim().replaceAll("\\s+", " ");
    }

    public static String email(String input) {
        if (input == null) return "";
        return input.trim().toLowerCase(Locale.ROOT);
    }

    public static String html(String input) {
        if (input == null) return "";
        return input
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#x27;");
    }

    public static int toInt(Object val, int defaultValue) {
        if (val == null) return defaultValue;
        if (val instanceof Number) return ((Number) val).intValue();
        try {
            return Integer.parseInt(String.valueOf(val).trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}