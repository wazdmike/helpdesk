<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<% String pageTitle = "Chamados"; %>
<%@ include file="/WEB-INF/views/_header.jspf" %>
<%
    List<ChamadoResumoDTO> linhas = (List<ChamadoResumoDTO>) request.getAttribute("chamados");
    StatusChamado statusFiltro = (StatusChamado) request.getAttribute("statusFiltro");
    String busca = (String) request.getAttribute("busca");
    boolean comSolicitante = true;
    String textoVazio = "Nenhum chamado encontrado para o filtro.";
%>
<div class="page-header">
    <div>
        <h1>Chamados</h1>
        <p class="subtitle"><%= linhas.size() %> resultado(s)</p>
    </div>
    <a href="<%= Url.to(request, "/chamados/novo") %>" class="btn btn-primary">
        <i class="bi bi-plus-lg me-1"></i>Novo chamado
    </a>
</div>

<form method="get" action="<%= Url.to(request, "/chamados") %>" class="card filter-bar reveal reveal-1">
    <div class="row g-2">
        <div class="col-md-5">
            <div class="input-icon">
                <i class="bi bi-search"></i>
                <input type="text" name="q" class="form-control" placeholder="Buscar por protocolo ou título..."
                       value="<%= Sanitize.html(busca) %>">
            </div>
        </div>
        <div class="col-md-4">
            <select name="status" class="form-select">
                <option value="">Todos os status</option>
                <% for (StatusChamado st : StatusChamado.values()) { %>
                    <option value="<%= st.name() %>" <%= st == statusFiltro ? "selected" : "" %>><%= st.getRotulo() %></option>
                <% } %>
            </select>
        </div>
        <div class="col-md-3">
            <button type="submit" class="btn btn-dark w-100"><i class="bi bi-funnel me-1"></i>Filtrar</button>
        </div>
    </div>
</form>

<div class="card reveal reveal-2">
    <div class="table-responsive">
        <%@ include file="/WEB-INF/views/_tabela-chamados.jspf" %>
    </div>
</div>
<%@ include file="/WEB-INF/views/_footer.jspf" %>
