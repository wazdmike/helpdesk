<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<% String pageTitle = "Painel"; %>
<%@ include file="/WEB-INF/views/_header.jspf" %>
<%
    EstatisticasDTO stats = (EstatisticasDTO) request.getAttribute("stats");
    List<ChamadoResumoDTO> linhas = (List<ChamadoResumoDTO>) request.getAttribute("recentes");
    boolean comSolicitante = false;
    String textoVazio = "Nenhum chamado encontrado.";

    String[][] cards = {
        {"Total", String.valueOf(stats.getTotal()), "bi-collection", "primary"},
        {"Abertos", String.valueOf(stats.getAbertos()), "bi-exclamation-circle", "danger"},
        {"Em atendimento", String.valueOf(stats.getEmAndamento()), "bi-hourglass-split", "warning"},
        {"Resolvidos / Fechados", String.valueOf(stats.getResolvidos()), "bi-check2-circle", "success"}
    };
%>
<div class="page-header">
    <div>
        <h1>Painel de Chamados</h1>
        <p class="subtitle">Olá, <%= Sanitize.html(navUser.getPrimeiroNome()) %>! Veja como estão os atendimentos.</p>
    </div>
    <a href="<%= Url.to(request, "/chamados/novo") %>" class="btn btn-primary">
        <i class="bi bi-plus-lg me-1"></i>Novo chamado
    </a>
</div>

<div class="row g-3 mb-4">
    <% int ordem = 1;
       for (String[] card : cards) { %>
    <div class="col-6 col-lg-3 reveal reveal-<%= ordem++ %>">
        <div class="card stat-card card-hover h-100">
            <div class="card-body">
                <span class="stat-icon <%= card[3] %>"><i class="bi <%= card[2] %>"></i></span>
                <div>
                    <div class="stat-value" data-countup="<%= card[1] %>"><%= card[1] %></div>
                    <div class="stat-label"><%= card[0] %></div>
                </div>
            </div>
        </div>
    </div>
    <% } %>
</div>

<div class="card reveal reveal-4">
    <div class="card-header d-flex justify-content-between align-items-center">
        <span class="fw-semibold">Chamados recentes</span>
        <a href="<%= Url.to(request, "/chamados") %>" class="small fw-medium text-decoration-none">
            Ver todos <i class="bi bi-arrow-right-short"></i>
        </a>
    </div>
    <div class="table-responsive">
        <%@ include file="/WEB-INF/views/_tabela-chamados.jspf" %>
    </div>
</div>
<%@ include file="/WEB-INF/views/_footer.jspf" %>
