<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%
    String pageTitle = "Entrar";
    String errorMsg = (String) request.getAttribute("error");
%>
<%@ include file="/WEB-INF/views/_head.jspf" %>
<body class="auth-page">
<div class="auth-card">
    <div class="text-center mb-4">
        <div class="brand-mark auth-logo"><i class="bi bi-headset"></i></div>
        <h1 class="h4 fw-bold mb-1">Bem-vindo de volta</h1>
        <p class="text-secondary small mb-0">Entre com sua conta para gerenciar chamados.</p>
    </div>

    <% if (errorMsg != null && !errorMsg.isBlank()) { %>
        <div class="alert alert-danger py-2 small d-flex align-items-center gap-2">
            <i class="bi bi-exclamation-triangle-fill"></i><%= Sanitize.html(errorMsg) %>
        </div>
    <% } %>

    <form method="post" action="<%= Url.to(request, "/login") %>">
        <div class="mb-3">
            <label class="form-label">E-mail</label>
            <div class="input-icon">
                <i class="bi bi-envelope"></i>
                <input type="email" name="email" class="form-control" placeholder="voce@exemplo.com" required autofocus>
            </div>
        </div>
        <div class="mb-4">
            <label class="form-label">Senha</label>
            <div class="input-icon">
                <i class="bi bi-lock"></i>
                <input type="password" name="senha" class="form-control" placeholder="Sua senha" required>
            </div>
        </div>
        <button type="submit" class="btn btn-primary w-100 py-2">Entrar</button>
    </form>

    <div class="text-center small mt-4 text-secondary">
        Ainda não tem conta? <a href="<%= Url.to(request, "/registro") %>" class="fw-semibold text-decoration-none">Criar conta</a>
    </div>
</div>
<%@ include file="/WEB-INF/views/_scripts.jspf" %>
</body>
</html>
