<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ page import="br.com.helpdesk.database.DbErrorDiagnosis" %>
<%!
    private static String fmt(String s) {
        return Sanitize.html(s)
                .replaceAll("`([^`]+)`", "<code>$1</code>")
                .replaceAll("\\*\\*([^*]+)\\*\\*", "<strong>$1</strong>");
    }
%>
<%
    String pageTitle = "Erro no banco de dados";

    DbErrorDiagnosis diag = (DbErrorDiagnosis) request.getAttribute("dbDiagnosis");
    if (diag == null) {
        Throwable ex = (Throwable) request.getAttribute("javax.servlet.error.exception");
        diag = ex != null
                ? DbErrorDiagnosis.from(ex)
                : DbErrorDiagnosis.fromMessage((String) request.getAttribute("errorMessage"));
    }

    String urlReconectar = Url.to(request, Url.currentPath(request));
%>
<%@ include file="/WEB-INF/views/_head.jspf" %>
<body class="auth-page" style="overflow-y: visible">
<div class="auth-card" style="max-width: 760px; padding: 0; overflow: hidden;">
    <div class="px-4 py-4 text-white" style="background: linear-gradient(135deg, #dc2626, #9f1239);">
        <h1 class="h5 fw-bold mb-1"><i class="bi bi-database-x me-2"></i><%= Sanitize.html(diag.getTitle()) %></h1>
        <small class="opacity-75">Helpdesk &bull; Erro de banco de dados</small>
    </div>

    <div class="p-4">
        <h2 class="h6 text-uppercase text-secondary fw-bold mb-2" style="font-size: .75rem; letter-spacing: .06em;">O que está acontecendo</h2>
        <div class="alert alert-danger mb-4"><%= Sanitize.html(diag.getExplanation()) %></div>

        <div class="p-3 mb-4 rounded-3 bg-light">
            <h2 class="h6 fw-bold mb-2"><i class="bi bi-wrench-adjustable me-1"></i>Como resolver</h2>
            <ol class="mb-0 text-secondary small ps-3">
                <% for (String passo : diag.getSteps()) { %>
                    <li class="mb-1"><%= fmt(passo) %></li>
                <% } %>
            </ol>
        </div>

        <h2 class="h6 text-uppercase text-secondary fw-bold mb-3" style="font-size: .75rem; letter-spacing: .06em;">Conexão configurada</h2>
        <div class="table-responsive mb-4">
            <table class="table table-modern table-bordered mb-0">
                <thead>
                    <tr><th>Banco</th><th>Host</th><th>Porta</th><th>Usuário</th><th>Database</th></tr>
                </thead>
                <tbody>
                    <tr>
                        <td><code><%= Sanitize.html(diag.getDriverLabel()) %></code></td>
                        <td><code><%= Sanitize.html(diag.getHost()) %></code></td>
                        <td><code><%= diag.getPort() %></code></td>
                        <td><code><%= Sanitize.html(diag.getUser()) %></code></td>
                        <td><code><%= Sanitize.html(diag.getDbName()) %></code></td>
                    </tr>
                </tbody>
            </table>
        </div>

        <details class="mb-4">
            <summary class="text-secondary small fw-semibold" style="cursor: pointer;">Mensagem técnica do erro</summary>
            <div class="p-3 mt-2 rounded-3 text-light small" style="background: #1e293b; font-family: monospace; word-break: break-all; white-space: pre-wrap; max-height: 220px; overflow: auto;"><%= Sanitize.html(diag.getTechnical()) %></div>
        </details>

        <div class="d-flex justify-content-end">
            <a href="<%= Sanitize.html(urlReconectar) %>" class="btn btn-primary px-4" data-no-loading>
                <i class="bi bi-arrow-repeat me-1"></i>Tentar reconectar
            </a>
        </div>
    </div>
</div>
<%@ include file="/WEB-INF/views/_scripts.jspf" %>
</body>
</html>
