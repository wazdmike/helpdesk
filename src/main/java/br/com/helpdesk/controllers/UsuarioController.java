package br.com.helpdesk.controllers;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import javax.servlet.ServletException;
import br.com.helpdesk.dto.UsuarioDTO;
import br.com.helpdesk.dto.UsuarioForm;
import br.com.helpdesk.enums.Perfil;
import br.com.helpdesk.models.Usuario;
import br.com.helpdesk.utils.RequestHelper;

public class UsuarioController extends BaseController {

    public void index() throws ServletException, IOException {
        String busca = RequestHelper.getString(req, "q", "");
        Perfil perfil = Perfil.parse(RequestHelper.getString(req, "perfil", ""));

        try {
            req.setAttribute("usuarios", Usuario.listAll(busca, perfil));
            req.setAttribute("busca", busca);
            req.setAttribute("perfilFiltro", perfil);
            render("/usuarios.jsp");
        } catch (SQLException e) {
            throw new ServletException("Erro ao listar usuários: " + e.getMessage(), e);
        }
    }

    public void editForm() throws ServletException, IOException {
        int id = RequestHelper.getInt(req, "id", 0);
        try {
            UsuarioDTO usuario = Usuario.findById(id);
            if (usuario == null) {
                flash("danger", "Usuário não encontrado.");
                redirect("/usuarios");
                return;
            }
            mostrarEdicao(usuario, null);
        } catch (SQLException e) {
            throw new ServletException("Erro ao carregar usuário: " + e.getMessage(), e);
        }
    }

    public void update() throws ServletException, IOException {
        UsuarioForm form = UsuarioForm.fromRequest(req);
        boolean editandoSi = form.getId() == currentUser().getId();

        UsuarioDTO atual;
        try {
            atual = Usuario.findById(form.getId());
        } catch (SQLException e) {
            throw new ServletException("Erro ao carregar usuário: " + e.getMessage(), e);
        }
        if (atual == null) {
            flash("danger", "Usuário não encontrado.");
            redirect("/usuarios");
            return;
        }

        if (editandoSi) {
            form.setPerfil(atual.getPerfil());
            form.setAtivo(atual.isAtivo());
        }

        try {
            Usuario.update(form);
            if (editandoSi) {
                startSession(Usuario.findById(form.getId()));
            }
            flash("success", "Usuário atualizado com sucesso.");
            redirect("/usuarios");
        } catch (IllegalArgumentException e) {
            mostrarEdicao(doFormulario(form, atual), e.getMessage());
        } catch (SQLIntegrityConstraintViolationException e) {
            mostrarEdicao(doFormulario(form, atual), "Este e-mail já está sendo usado por outro usuário.");
        } catch (SQLException e) {
            throw new ServletException("Erro ao atualizar usuário: " + e.getMessage(), e);
        }
    }

    public void delete() throws ServletException, IOException {
        int id = RequestHelper.getInt(req, "id", 0);

        if (id == currentUser().getId()) {
            flash("danger", "Você não pode excluir a sua própria conta.");
            redirect("/usuarios");
            return;
        }

        try {
            Usuario.delete(id);
            flash("success", "Usuário excluído com sucesso.");
        } catch (IllegalArgumentException e) {
            flash("danger", e.getMessage());
        } catch (SQLIntegrityConstraintViolationException e) {
            flash("danger", "Este usuário possui registros vinculados e não pode ser excluído. Desative a conta em vez de excluir.");
        } catch (SQLException e) {
            throw new ServletException("Erro ao excluir usuário: " + e.getMessage(), e);
        }
        redirect("/usuarios");
    }

    private void mostrarEdicao(UsuarioDTO usuario, String erro) throws ServletException, IOException {
        req.setAttribute("usuarioEdit", usuario);
        req.setAttribute("editandoSi", usuario.getId() == currentUser().getId());
        req.setAttribute("error", erro);
        render("/usuario-editar.jsp");
    }

    private UsuarioDTO doFormulario(UsuarioForm form, UsuarioDTO atual) {
        UsuarioDTO dto = new UsuarioDTO();
        dto.setId(form.getId());
        dto.setNome(form.getNome());
        dto.setEmail(form.getEmail());
        dto.setTelefone(form.getTelefone());
        dto.setPerfil(form.getPerfil() != null ? form.getPerfil() : atual.getPerfil());
        dto.setAtivo(form.isAtivo());
        dto.setCriadoEm(atual.getCriadoEm());
        return dto;
    }
}
