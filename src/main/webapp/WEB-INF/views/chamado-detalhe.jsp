<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<% String pageTitle = "Chamado"; %>
<%@ include file="/WEB-INF/views/_header.jspf" %>
<%
    ChamadoDTO c = (ChamadoDTO) request.getAttribute("chamado");
    List<InteracaoDTO> interacoes = (List<InteracaoDTO>) request.getAttribute("interacoes");
    boolean equipe = navUser.getPerfil().isEquipe();
%>
<div class="page-header">
    <div>
        <span class="badge text-bg-dark mb-2"><%= Sanitize.html(c.getProtocolo()) %></span>
        <h1><%= Sanitize.html(c.getTitulo()) %></h1>
    </div>
    <a href="<%= Url.to(request, "/chamados") %>" class="btn btn-outline-secondary">
        <i class="bi bi-arrow-left me-1"></i>Voltar
    </a>
</div>

<div class="row g-4">
    <div class="col-lg-8">
        <div class="card mb-4 reveal reveal-1">
            <div class="card-body p-4">
                <div class="text-secondary small mb-3">
                    Solicitante: <strong class="text-body"><%= Sanitize.html(c.getSolicitanteNome()) %></strong>
                    &middot; Categoria: <strong class="text-body"><%= Sanitize.html(c.getCategoriaNome()) %></strong>
                </div>
                <p class="msg-text"><%= Sanitize.html(c.getDescricao()) %></p>
                <% if (c.getSolucao() != null && !c.getSolucao().isBlank()) { %>
                    <div class="alert alert-success mt-4 mb-0">
                        <i class="bi bi-check-circle-fill me-1"></i>
                        <strong>Solução registrada:</strong> <%= Sanitize.html(c.getSolucao()) %>
                    </div>
                <% } %>
            </div>
        </div>

        <h2 class="h5 fw-bold mb-3">Histórico de atendimento</h2>
        <% if (interacoes.isEmpty()) { %>
            <p class="text-secondary">Nenhuma interação registrada até o momento.</p>
        <% } else {
            for (InteracaoDTO item : interacoes) { %>
            <div class="msg">
                <span class="avatar"><%= Sanitize.html(Formato.iniciais(item.getAutorNome())) %></span>
                <div class="msg-body">
                    <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-1">
                        <span class="fw-semibold small">
                            <%= Sanitize.html(item.getAutorNome()) %>
                            <span class="<%= item.getAutorPerfil().getBadgeClass() %> ms-1" style="font-size: .65rem;"><%= item.getAutorPerfil().getRotulo() %></span>
                        </span>
                        <span class="text-secondary small"><%= Formato.dataHora(item.getCriadoEm()) %></span>
                    </div>
                    <p class="msg-text"><%= Sanitize.html(item.getMensagem()) %></p>
                </div>
            </div>
        <%  }
           } %>

        <div class="card mt-4">
            <div class="card-body p-4">
                <form method="post" action="<%= Url.to(request, "/chamados/responder") %>">
                    <input type="hidden" name="chamado_id" value="<%= c.getId() %>">
                    <div class="mb-3">
                        <label class="form-label">Nova resposta / comentário</label>
                        <textarea name="mensagem" rows="3" class="form-control" required></textarea>
                    </div>
                    <% if (equipe) { %>
                        <div class="mb-3">
                            <label class="form-label">Atualizar status ao responder</label>
                            <select name="status" class="form-select">
                                <option value="">Manter atual</option>
                                <% for (StatusChamado st : StatusChamado.values()) {
                                       if (st == StatusChamado.ABERTO) continue; %>
                                    <option value="<%= st.name() %>"><%= st.getRotulo() %></option>
                                <% } %>
                            </select>
                        </div>
                    <% } %>
                    <button type="submit" class="btn btn-primary"><i class="bi bi-send me-1"></i>Enviar resposta</button>
                </form>
            </div>
        </div>
    </div>

    <div class="col-lg-4">
        <div class="card reveal reveal-2">
            <div class="card-body p-4">
                <h2 class="h6 fw-bold mb-3">Informações</h2>
                <dl class="info-list mb-0">
                    <dt>Status</dt>
                    <dd><span class="<%= c.getStatus().getBadgeClass() %>"><%= c.getStatus().getRotulo() %></span></dd>
                    <dt>Prioridade</dt>
                    <dd><span class="<%= c.getPrioridade().getBadgeClass() %>"><%= c.getPrioridade().getRotulo() %></span></dd>
                    <dt>Técnico</dt>
                    <dd><%= c.getTecnicoNome() != null ? Sanitize.html(c.getTecnicoNome()) : "Não atribuído" %></dd>
                    <dt>Aberto em</dt>
                    <dd><%= Formato.dataHora(c.getCriadoEm()) %></dd>
                    <dt>Última atualização</dt>
                    <dd class="mb-0"><%= Formato.dataHora(c.getAtualizadoEm()) %></dd>
                </dl>

                <% if (equipe) { %>
                    <hr class="my-4">
                    <form method="post" action="<%= Url.to(request, "/chamados/status") %>">
                        <input type="hidden" name="chamado_id" value="<%= c.getId() %>">
                        <div class="mb-2">
                            <label class="form-label small">Alterar status</label>
                            <select name="status" class="form-select form-select-sm">
                                <% for (StatusChamado st : StatusChamado.values()) { %>
                                    <option value="<%= st.name() %>" <%= st == c.getStatus() ? "selected" : "" %>><%= st.getRotulo() %></option>
                                <% } %>
                            </select>
                        </div>
                        <div class="mb-3">
                            <label class="form-label small">Solução (opcional)</label>
                            <textarea name="solucao" rows="2" class="form-control form-control-sm"></textarea>
                        </div>
                        <button type="submit" class="btn btn-success btn-sm w-100">Salvar status</button>
                    </form>
                <% } %>
            </div>
        </div>
    </div>
</div>
<%@ include file="/WEB-INF/views/_footer.jspf" %>
