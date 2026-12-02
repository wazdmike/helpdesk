package br.com.helpdesk.controllers;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import javax.servlet.ServletException;
import javax.servlet.http.HttpSession;
import br.com.helpdesk.dto.RegistroForm;
import br.com.helpdesk.dto.UsuarioDTO;
import br.com.helpdesk.enums.Perfil;
import br.com.helpdesk.models.Usuario;
import br.com.helpdesk.utils.RequestHelper;

public class AuthController extends BaseController {

    public void loginForm() throws ServletException, IOException {
        if (currentUser() != null) {
            redirect("/dashboard");
            return;
        }
        render("/login.jsp");
    }

    public void login() throws ServletException, IOException {
        String email = RequestHelper.getString(req, "email", "");
        String senha = RequestHelper.getString(req, "senha", "");

        if (email.isBlank() || senha.isBlank()) {
            req.setAttribute("error", "Informe seu e-mail e senha.");
            render("/login.jsp");
            return;
        }

        try {
            UsuarioDTO user = Usuario.authenticate(email, senha);

            // criar administrador no primeiro acesso - sem seed
            if (user == null && Usuario.count() == 0) {
                Usuario.create("Administrador", email, null, senha, Perfil.ADMIN);
                user = Usuario.authenticate(email, senha);
            }

            if (user == null) {
                req.setAttribute("error", "E-mail ou senha inválidos.");
                render("/login.jsp");
                return;
            }

            startSession(user);
            redirect("/dashboard");
        } catch (SQLException e) {
            req.setAttribute("error", "Erro de banco ao autenticar: " + e.getMessage());
            render("/login.jsp");
        }
    }

    public void logout() throws IOException {
        HttpSession session = req.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        redirect("/login");
    }

    public void registroForm() throws ServletException, IOException {
        if (currentUser() != null) {
            redirect("/dashboard");
            return;
        }
        req.setAttribute("form", new RegistroForm());
        render("/registro.jsp");
    }

    public void registro() throws ServletException, IOException {
        if (currentUser() != null) {
            redirect("/dashboard");
            return;
        }

        RegistroForm form = RegistroForm.fromRequest(req);
        req.setAttribute("form", form);

        try {
            startSession(Usuario.register(form));
            flash("success", "Conta criada com sucesso! Bem-vindo(a) ao Helpdesk.");
            redirect("/dashboard");
        } catch (IllegalArgumentException e) {
            erroRegistro(e.getMessage());
        } catch (SQLIntegrityConstraintViolationException e) {
            erroRegistro("Este e-mail já está cadastrado.");
        } catch (SQLException e) {
            erroRegistro("Não foi possível criar a conta: " + e.getMessage());
        }
    }

    private void erroRegistro(String mensagem) throws ServletException, IOException {
        req.setAttribute("error", mensagem);
        render("/registro.jsp");
    }
}
