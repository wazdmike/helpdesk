package br.com.helpdesk.utils;

import javax.servlet.http.HttpServletRequest;

public final class Url {

    private Url() {}

    public static String to(HttpServletRequest req, String path) {
        String ctx = (req != null && req.getContextPath() != null) ? req.getContextPath() : "";
        String cleanPath = (path == null) ? "" : path.trim();
        if (!cleanPath.startsWith("/")) {
            cleanPath = "/" + cleanPath;
        }
        return ctx + cleanPath;
    }

    public static String asset(HttpServletRequest req, String assetPath) {
        return to(req, "/assets/" + (assetPath == null ? "" : assetPath.replaceFirst("^/+", "")));
    }

    // Caminho da requisição original (sem o context path), mesmo dentro de um forward para JSP.
    public static String currentPath(HttpServletRequest req) {
        Object forwarded = req.getAttribute("javax.servlet.forward.request_uri");
        String uri = forwarded != null ? forwarded.toString() : req.getRequestURI();
        String ctx = req.getContextPath();
        if (ctx != null && !ctx.isEmpty() && uri.startsWith(ctx)) {
            uri = uri.substring(ctx.length());
        }
        return uri.isEmpty() ? "/" : uri;
    }
}
