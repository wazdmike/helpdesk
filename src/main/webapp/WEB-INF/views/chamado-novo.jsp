<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<% String pageTitle = "Novo chamado"; %>
<%@ include file="/WEB-INF/views/_header.jspf" %>
<%
    List<CategoriaDTO> categorias = (List<CategoriaDTO>) request.getAttribute("categorias");
    ChamadoForm form = (ChamadoForm) request.getAttribute("form");
    String errorMsg = (String) request.getAttribute("error");
    Prioridade prioridadeSel = form.getPrioridade() != null ? form.getPrioridade() : Prioridade.MEDIA;
%>
<div class="page-header">
    <div>
        <h1>Abrir novo chamado</h1>
        <p class="subtitle">Descreva o problema com o máximo de detalhes para agilizar o atendimento.</p>
    </div>
</div>

<% if (errorMsg != null && !errorMsg.isBlank()) { %>
    <div class="alert alert-danger d-flex align-items-center gap-2">
        <i class="bi bi-exclamation-triangle-fill"></i><%= Sanitize.html(errorMsg) %>
    </div>
<% } %>

<div class="card reveal reveal-1">
    <div class="card-body p-4">
        <form method="post" action="<%= Url.to(request, "/chamados/novo") %>">
            <div class="row g-3 mb-3">
                <div class="col-md-6">
                    <label class="form-label">Categoria</label>
                    <select name="categoria_id" class="form-select" required>
                        <option value="">Selecione...</option>
                        <% for (CategoriaDTO cat : categorias) { %>
                            <option value="<%= cat.getId() %>" <%= cat.getId() == form.getCategoriaId() ? "selected" : "" %>>
                                <%= Sanitize.html(cat.getNome()) %> (SLA: <%= cat.getSlaHoras() %>h)
                            </option>
                        <% } %>
                    </select>
                </div>
                <div class="col-md-6">
                    <label class="form-label">Prioridade</label>
                    <select name="prioridade" class="form-select">
                        <% for (Prioridade p : Prioridade.values()) { %>
                            <option value="<%= p.name() %>" <%= p == prioridadeSel ? "selected" : "" %>><%= p.getRotulo() %></option>
                        <% } %>
                    </select>
                </div>
            </div>
            <div class="mb-3">
                <label class="form-label">Título</label>
                <input type="text" name="titulo" class="form-control" maxlength="150" required
                       value="<%= Sanitize.html(form.getTitulo()) %>">
            </div>
            <div class="mb-4">
                <label class="form-label">Descrição detalhada</label>
                <textarea name="descricao" rows="6" class="form-control" required><%= Sanitize.html(form.getDescricao()) %></textarea>
            </div>
            <div class="d-flex gap-2">
                <button type="submit" class="btn btn-primary"><i class="bi bi-send me-1"></i>Registrar chamado</button>
                <a href="<%= Url.to(request, "/chamados") %>" class="btn btn-outline-secondary">Cancelar</a>
            </div>
        </form>
    </div>
</div>
<%@ include file="/WEB-INF/views/_footer.jspf" %>
