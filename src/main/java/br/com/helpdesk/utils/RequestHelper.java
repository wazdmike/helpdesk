package br.com.helpdesk.utils;

import javax.servlet.http.HttpServletRequest;

public final class RequestHelper {

    private RequestHelper() {}

    public static String getString(HttpServletRequest req, String param, String defaultValue) {
        if (req == null || param == null) return defaultValue;
        String val = req.getParameter(param);
        return (val == null || val.isBlank()) ? defaultValue : val.trim();
    }

    public static int getInt(HttpServletRequest req, String param, int defaultValue) {
        if (req == null || param == null) return defaultValue;
        String val = req.getParameter(param);
        if (val == null || val.isBlank()) return defaultValue;
        try {
            return Integer.parseInt(val.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}