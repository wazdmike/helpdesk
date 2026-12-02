package br.com.helpdesk.utils;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.servlet.ServletContext;

public final class Config {

    private static ServletContext servletContext;
    private static Map<String, Object> rootConfig = new LinkedHashMap<>();
    private static boolean loaded = false;

    private Config() {}

    public static synchronized void bindServletContext(ServletContext context) {
        if (context != null) {
            servletContext = context;
            if (!loaded) {
                reload();
            }
        }
    }

    public static synchronized void reload() {
        rootConfig = new LinkedHashMap<>();
        String rawJson = readResourceText("WEB-INF/etc/config.json");
        if (rawJson != null && !rawJson.isBlank()) {
            rootConfig = parseJsonMap(rawJson);
        }
        loaded = true;
    }

    public static Object get(String key, Object defaultValue) {
        if (!loaded) {
            reload();
        }
        if (key == null || key.isBlank()) {
            return defaultValue;
        }
        String[] parts = key.split("\\.");
        Object current = rootConfig;
        for (String part : parts) {
            if (!(current instanceof Map<?, ?>)) {
                return defaultValue;
            }
            Map<?, ?> map = (Map<?, ?>) current;
            if (!map.containsKey(part)) {
                return defaultValue;
            }
            current = map.get(part);
        }
        return current != null ? current : defaultValue;
    }

    public static String getString(String key, String defaultValue) {
        Object val = get(key, defaultValue);
        return val != null ? String.valueOf(val) : defaultValue;
    }

    public static int getInt(String key, int defaultValue) {
        Object val = get(key, defaultValue);
        if (val instanceof Number) {
            return ((Number) val).intValue();
        }
        if (val != null) {
            try {
                return Integer.parseInt(String.valueOf(val).trim());
            } catch (NumberFormatException ignored) {
            }
        }
        return defaultValue;
    }

    public static boolean getBoolean(String key, boolean defaultValue) {
        Object val = get(key, defaultValue);
        if (val instanceof Boolean) {
            return (Boolean) val;
        }
        if (val != null) {
            return Boolean.parseBoolean(String.valueOf(val).trim());
        }
        return defaultValue;
    }

    public static String readResourceText(String relativeWebappPath) {
        String clean = relativeWebappPath == null ? "" : relativeWebappPath.replaceFirst("^/+", "");
        if (servletContext != null) {
            try (InputStream in = servletContext.getResourceAsStream("/" + clean)) {
                if (in != null) {
                    return readAllBytesAsString(in);
                }
            } catch (IOException ignored) {
            }
        }

        File candidate = new File("src/main/webapp", clean);
        if (candidate.exists() && candidate.isFile()) {
            try (InputStream in = new FileInputStream(candidate)) {
                return readAllBytesAsString(in);
            } catch (IOException ignored) {
            }
        }

        try (InputStream in = Config.class.getClassLoader().getResourceAsStream(clean)) {
            if (in != null) {
                return readAllBytesAsString(in);
            }
        } catch (IOException ignored) {
        }
        return null;
    }

    private static String readAllBytesAsString(InputStream in) throws IOException {
        return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> parseJsonMap(String json) {
        try {
            com.google.gson.Gson gson = new com.google.gson.Gson();
            Map<String, Object> parsed = gson.fromJson(json, Map.class);
            return parsed != null ? parsed : Collections.emptyMap();
        } catch (Throwable ignored) {
            return Collections.emptyMap();
        }
    }
}