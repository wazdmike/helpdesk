package br.com.helpdesk.controllers;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Collections;
import java.util.List;
import javax.servlet.ServletException;
import br.com.helpdesk.dto.CategoriaDTO;
import br.com.helpdesk.dto.ChamadoDTO;
import br.com.helpdesk.dto.ChamadoForm;
import br.com.helpdesk.dto.ChamadoResumoDTO;
import br.com.helpdesk.enums.StatusChamado;
import br.com.helpdesk.models.Categoria;
import br.com.helpdesk.models.Chamado;
import br.com.helpdesk.models.ChamadoInteracao;
import br.com.helpdesk.utils.RequestHelper;

public class ChamadoController extends BaseController {

    private static final int CHAMADOS_RECENTES = 8;

    public void dashboard() throws ServletException, IOException {
        try {
            List<ChamadoResumoDTO> chamados = Chamado.listVisible(currentUser(), null, null);
            req.setAttribute("stats", Chamado.summaryStats(chamados));
            req.setAttribute("recentes", chamados.subList(0, Math.min(CHAMADOS_RECENTES, chamados.size())));
            render("/dashboard.jsp");
        } catch (SQLException e) {
            throw new ServletException("Erro ao carregar painel: " + e.getMessage(), e);
        }
    }

    public void index() throws ServletException, IOException {
        StatusChamado status = StatusChamado.parse(RequestHelper.getString(req, "status", ""));
        String busca = RequestHelper.getString(req, "q", "");

        try {
            req.setAttribute("chamados", Chamado.listVisible(currentUser(), status, busca));
            req.setAttribute("statusFiltro", status);
            req.setAttribute("busca", busca);
            render("/chamados.jsp");
        } catch (SQLException e) {
            throw new ServletException("Erro ao listar chamados: " + e.getMessage(), e);
        }
    }

    public void createForm() throws ServletException, IOException {
        try {
            req.setAttribute("categorias", Categoria.all());
            req.setAttribute("form", new ChamadoForm());
            render("/chamado-novo.jsp");
        } catch (SQLException e) {
            throw new ServletException("Erro ao carregar categorias: " + e.getMessage(), e);
        }
    }

    public void store() throws ServletException, IOException {
        ChamadoForm form = ChamadoForm.fromRequest(req);

        try {
            long novoId = Chamado.create(currentUser().getId(), form);
            flash("success", "Chamado aberto com sucesso!");
            redirect("/chamados/ver?id=" + novoId);
        } catch (IllegalArgumentException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("form", form);
            req.setAttribute("categorias", categoriasOuVazio());
            render("/chamado-novo.jsp");
        } catch (SQLException e) {
            throw new ServletException("Erro ao salvar chamado: " + e.getMessage(), e);
        }
    }

    public void show() throws ServletException, IOException {
        int id = RequestHelper.getInt(req, "id", 0);

        try {
            ChamadoDTO chamado = Chamado.findById(id);
            if (chamado == null) {
                resp.sendError(404, "Chamado não encontrado.");
                return;
            }
            if (!Chamado.canAccess(chamado, currentUser())) {
                resp.sendError(403, "Você não tem permissão para visualizar este chamado.");
                return;
            }

            req.setAttribute("chamado", chamado);
            req.setAttribute("interacoes", ChamadoInteracao.listByChamado(id));
            render("/chamado-detalhe.jsp");
        } catch (SQLException e) {
            throw new ServletException("Erro ao abrir detalhes do chamado: " + e.getMessage(), e);
        }
    }

    public void responder() throws ServletException, IOException {
        int chamadoId = RequestHelper.getInt(req, "chamado_id", 0);
        String mensagem = RequestHelper.getString(req, "mensagem", "");
        StatusChamado novoStatus = StatusChamado.parse(RequestHelper.getString(req, "status", ""));

        try {
            if (mensagem.isBlank()) {
                flash("danger", "Digite uma mensagem antes de enviar.");
            } else {
                Chamado.addResposta(chamadoId, currentUser(), mensagem, novoStatus);
                flash("success", "Resposta registrada no chamado.");
            }
            redirect("/chamados/ver?id=" + chamadoId);
        } catch (SecurityException e) {
            resp.sendError(403, e.getMessage());
        } catch (SQLException | IllegalArgumentException e) {
            throw new ServletException("Erro ao responder chamado: " + e.getMessage(), e);
        }
    }

    public void updateStatus() throws ServletException, IOException {
        int chamadoId = RequestHelper.getInt(req, "chamado_id", 0);
        StatusChamado status = StatusChamado.parse(RequestHelper.getString(req, "status", ""));
        String solucao = RequestHelper.getString(req, "solucao", "");

        if (status == null) {
            flash("danger", "Status inválido.");
            redirect("/chamados/ver?id=" + chamadoId);
            return;
        }

        try {
            Chamado.updateStatusAndSolucao(chamadoId, currentUser().getId(), status, solucao);
            flash("success", "Status do chamado atualizado.");
            redirect("/chamados/ver?id=" + chamadoId);
        } catch (SQLException | IllegalArgumentException e) {
            throw new ServletException("Erro ao atualizar status: " + e.getMessage(), e);
        }
    }

    private List<CategoriaDTO> categoriasOuVazio() {
        try {
            return Categoria.all();
        } catch (SQLException e) {
            return Collections.emptyList();
        }
    }
}
