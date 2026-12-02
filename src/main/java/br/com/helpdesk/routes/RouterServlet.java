package br.com.helpdesk.routes;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.lang.reflect.Method;
import java.lang.reflect.Type;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import javax.servlet.ServletConfig;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import br.com.helpdesk.controllers.BaseController;
import br.com.helpdesk.database.DBConnection;
import br.com.helpdesk.database.DatabaseProvisioner;
import br.com.helpdesk.database.DbErrorDiagnosis;
import br.com.helpdesk.dto.UsuarioDTO;
import br.com.helpdesk.utils.Config;
import br.com.helpdesk.utils.JsonResponse;

@WebServlet(name = "RouterServlet", urlPatterns = {"/"})
public class RouterServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private List<RouteDefinition> routes = Collections.emptyList();

    public static class RouteDefinition {
        public String method;
        public String path;
        public String controller;
        public String action;
        public boolean auth;
        public List<String> roles;
    }

    @Override
    public void init(ServletConfig config) throws ServletException {
        super.init(config);
        Config.bindServletContext(config.getServletContext());
        loadRoutes();
        try {
            DatabaseProvisioner.checkAndProvision();
        } catch (Exception e) {
            log("Banco de dados indisponível na inicialização: " + e.getMessage());
        }
    }

    private synchronized void loadRoutes() {
        String routesPath = Config.getString("paths.routes", "WEB-INF/etc/routes.json");
        String json = Config.readResourceText(routesPath);
        if (json == null || json.isBlank()) {
            routes = Collections.emptyList();
            return;
        }
        try {
            Gson gson = new Gson();
            Type rootType = new TypeToken<Map<String, List<RouteDefinition>>>() {}.getType();
            Map<String, List<RouteDefinition>> parsed = gson.fromJson(json, rootType);
            List<RouteDefinition> list = (parsed != null && parsed.get("routes") != null)
                    ? parsed.get("routes")
                    : new ArrayList<>();
            this.routes = list;
        } catch (Exception e) {
            throw new IllegalStateException("Erro ao ler arquivo de rotas '" + routesPath + "': " + e.getMessage(), e);
        }
    }

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        resp.setCharacterEncoding("UTF-8");
        Config.bindServletContext(getServletContext());

        if (Config.getBoolean("app.debug", false)) {
            loadRoutes();
        }

        try {
            DatabaseProvisioner.checkAndProvision();
        } catch (SQLException | RuntimeException e) {
            renderDatabaseError(req, resp, e);
            return;
        }

        String httpMethod = req.getMethod().toUpperCase();
        String path = extractPath(req);

        RouteDefinition matchedPathOnly = null;
        RouteDefinition matchedRoute = null;

        for (RouteDefinition r : routes) {
            if (r.path != null && normalizePath(r.path).equals(path)) {
                matchedPathOnly = r;
                if (r.method != null && r.method.trim().equalsIgnoreCase(httpMethod)) {
                    matchedRoute = r;
                    break;
                }
            }
        }

        if (matchedRoute == null) {
            if (matchedPathOnly != null) {
                renderErrorPage(
                        req,
                        resp,
                        HttpServletResponse.SC_METHOD_NOT_ALLOWED,
                        "Método HTTP não permitido",
                        "A rota '" + path + "' não aceita requisições " + httpMethod
                                + " (esperado: " + matchedPathOnly.method + ").",
                        null
                );
            } else {
                renderErrorPage(
                        req,
                        resp,
                        HttpServletResponse.SC_NOT_FOUND,
                        "Rota não encontrada",
                        "Nenhuma rota foi registrada para '" + httpMethod + " " + path + "' em WEB-INF/etc/routes.json.",
                        null
                );
            }
            return;
        }

        if (matchedRoute.auth && !isAuthorized(req, resp, matchedRoute, path)) {
            return;
        }

        try {
            Class<?> clazz = Class.forName(matchedRoute.controller);
            Object instance = clazz.getDeclaredConstructor().newInstance();
            if (instance instanceof BaseController) {
                ((BaseController) instance).initContext(req, resp);
            }
            Method method = clazz.getMethod(matchedRoute.action);
            method.invoke(instance);
        } catch (Exception e) {
            Throwable cause = (e.getCause() != null) ? e.getCause() : e;
            if (isDatabaseFailure(cause) && !resp.isCommitted()) {
                renderDatabaseError(req, resp, cause);
                return;
            }
            if (cause instanceof ServletException) {
                throw (ServletException) cause;
            }
            if (cause instanceof IOException) {
                throw (IOException) cause;
            }
            if (cause instanceof RuntimeException) {
                throw (RuntimeException) cause;
            }
            throw new ServletException(cause);
        }
    }

    private boolean isAuthorized(HttpServletRequest req, HttpServletResponse resp, RouteDefinition route, String path)
            throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        Object logado = session != null ? session.getAttribute(BaseController.SESSION_USER) : null;

        if (!(logado instanceof UsuarioDTO)) {
            if (isAjaxOrJson(req)) {
                JsonResponse.error(resp, HttpServletResponse.SC_UNAUTHORIZED, "Sessão expirada ou não autenticada.");
            } else {
                resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                req.getRequestDispatcher("/WEB-INF/views/erros/401.jsp").forward(req, resp);
            }
            return false;
        }

        if (route.roles == null || route.roles.isEmpty()) {
            return true;
        }

        String perfil = ((UsuarioDTO) logado).getPerfil().name();
        for (String permitido : route.roles) {
            if (permitido != null && permitido.trim().equalsIgnoreCase(perfil)) {
                return true;
            }
        }
        renderErrorPage(req, resp, HttpServletResponse.SC_FORBIDDEN, "Acesso negado",
                "Seu perfil (" + perfil + ") não tem permissão para acessar '" + path + "'.", null);
        return false;
    }

    private String extractPath(HttpServletRequest req) {
        String uri = req.getRequestURI();
        String ctx = req.getContextPath();
        String path = (ctx != null && !ctx.isEmpty() && uri.startsWith(ctx))
                ? uri.substring(ctx.length())
                : uri;
        return normalizePath(path);
    }

    private String normalizePath(String path) {
        if (path == null || path.isBlank()) return "/";
        String clean = path.trim();
        if (!clean.startsWith("/")) clean = "/" + clean;
        if (clean.length() > 1 && clean.endsWith("/")) {
            clean = clean.substring(0, clean.length() - 1);
        }
        return clean;
    }

    private boolean isAjaxOrJson(HttpServletRequest req) {
        String accept = req.getHeader("Accept");
        String requestedWith = req.getHeader("X-Requested-With");
        return (accept != null && accept.contains("application/json"))
                || "XMLHttpRequest".equalsIgnoreCase(requestedWith);
    }

    private void renderErrorPage(
            HttpServletRequest req,
            HttpServletResponse resp,
            int statusCode,
            String title,
            String message,
            String technicalDetail
    ) throws ServletException, IOException {
        resp.setStatus(statusCode);
        req.setAttribute("errorStatus", statusCode);
        req.setAttribute("errorTitle", title);
        req.setAttribute("errorMessage", message);
        req.setAttribute("errorDetail", technicalDetail);

        String targetView;
        if (isDatabaseError(technicalDetail, message)) {
            java.util.Map<String, Object> errInfo = new java.util.LinkedHashMap<>();
            errInfo.put("message", message);
            java.util.Map<String, Object> details = new java.util.LinkedHashMap<>();
            if (technicalDetail != null) {
                details.put("jdbc_error", technicalDetail);
            }
            errInfo.put("details", details);
            req.setAttribute("errorDetails", errInfo);
            req.setAttribute("dbDiagnosis",
                    DbErrorDiagnosis.fromMessage(technicalDetail != null ? technicalDetail : message));
            targetView = "/WEB-INF/views/erros/erro-db.jsp";
        } else if (statusCode == HttpServletResponse.SC_UNAUTHORIZED) {
            targetView = "/WEB-INF/views/erros/401.jsp";
        } else if (statusCode == HttpServletResponse.SC_FORBIDDEN) {
            targetView = "/WEB-INF/views/erros/403.jsp";
        } else if (statusCode == HttpServletResponse.SC_NOT_FOUND) {
            targetView = "/WEB-INF/views/erros/404.jsp";
        } else if (statusCode >= 500) {
            targetView = "/WEB-INF/views/erros/500.jsp";
        } else {
            targetView = "/WEB-INF/views/erro.jsp";
        }

        req.getRequestDispatcher(targetView).forward(req, resp);
    }

    private void renderDatabaseError(HttpServletRequest req, HttpServletResponse resp, Throwable error)
            throws ServletException, IOException {
        DbErrorDiagnosis diagnosis = DbErrorDiagnosis.from(error);
        log("[DB] " + diagnosis.getTitle() + " -> " + diagnosis.getTechnical());

        if (isAjaxOrJson(req)) {
            JsonResponse.error(resp, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    diagnosis.getTitle() + ". " + diagnosis.getExplanation());
            return;
        }

        resp.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        req.setAttribute("dbDiagnosis", diagnosis);
        req.getRequestDispatcher("/WEB-INF/views/erros/erro-db.jsp").forward(req, resp);
    }

    private boolean isDatabaseFailure(Throwable error) {
        Throwable current = error;
        int depth = 0;
        while (current != null && depth < 10) {
            if (current instanceof SQLException) {
                return true;
            }
            current = current.getCause() == current ? null : current.getCause();
            depth++;
        }
        return false;
    }

    private boolean isDatabaseError(String detail, String message) {
        String combined = ((detail != null ? detail : "") + " " + (message != null ? message : "")).toLowerCase();
        return combined.contains("sqlexception")
                || combined.contains("jdbc")
                || combined.contains("communications link failure")
                || combined.contains("access denied")
                || combined.contains("unknown database")
                || combined.contains("connection refused");
    }
    
    @Override
    public void destroy() {
        DBConnection.closeAll();
        super.destroy();
    }
}