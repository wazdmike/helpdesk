package br.com.helpdesk.controllers;

import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import br.com.helpdesk.dto.UsuarioDTO;
import br.com.helpdesk.utils.Url;

public abstract class BaseController {

    public static final String SESSION_USER = "usuario";

    protected HttpServletRequest req;
    protected HttpServletResponse resp;

    public void initContext(HttpServletRequest req, HttpServletResponse resp) {
        this.req = req;
        this.resp = resp;
    }

    protected void render(String view) throws ServletException, IOException {
        String path = view.startsWith("/") ? view : "/" + view;
        req.getRequestDispatcher("/WEB-INF/views" + path).forward(req, resp);
    }

    protected void redirect(String path) throws IOException {
        resp.sendRedirect(Url.to(req, path));
    }

    protected UsuarioDTO currentUser() {
        HttpSession session = req.getSession(false);
        Object user = session != null ? session.getAttribute(SESSION_USER) : null;
        return user instanceof UsuarioDTO ? (UsuarioDTO) user : null;
    }

    protected void startSession(UsuarioDTO user) {
        req.getSession(true).setAttribute(SESSION_USER, user);
    }

    protected void flash(String type, String message) {
        HttpSession session = req.getSession(true);
        session.setAttribute("flash_type", type);
        session.setAttribute("flash_message", message);
    }
}
