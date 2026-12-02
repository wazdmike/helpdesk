<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%
    String pageTitle = "Criar conta";
    String errorMsg = (String) request.getAttribute("error");
    RegistroForm form = (RegistroForm) request.getAttribute("form");
    if (form == null) form = new RegistroForm();
%>
<%@ include file="/WEB-INF/views/_head.jspf" %>
<body class="auth-page">
<div class="auth-card wide">
    <div class="text-center mb-4">
        <div class="brand-mark auth-logo"><i class="bi bi-person-plus"></i></div>
        <h1 class="h4 fw-bold mb-1">Criar conta</h1>
        <p class="text-secondary small mb-0">Cadastre-se para abrir e acompanhar seus chamados.</p>
    </div>

    <% if (errorMsg != null && !errorMsg.isBlank()) { %>
        <div class="alert alert-danger py-2 small d-flex align-items-center gap-2">
            <i class="bi bi-exclamation-triangle-fill"></i><%= Sanitize.html(errorMsg) %>
        </div>
    <% } %>

    <form method="post" action="<%= Url.to(request, "/registro") %>">
        <div class="mb-3">
            <label class="form-label">Nome completo</label>
            <input type="text" name="nome" class="form-control" maxlength="120" required autofocus
                   value="<%= Sanitize.html(form.getNome()) %>">
        </div>
        <div class="row g-3 mb-3">
            <div class="col-sm-7">
                <label class="form-label">E-mail</label>
                <input type="email" name="email" class="form-control" maxlength="120" required
                       value="<%= Sanitize.html(form.getEmail()) %>">
            </div>
            <div class="col-sm-5">
                <label class="form-label">Telefone <span class="text-secondary fw-normal">(opcional)</span></label>
                <input type="tel" name="telefone" class="form-control" maxlength="30" placeholder="(11) 99999-0000"
                       value="<%= Sanitize.html(form.getTelefone()) %>">
            </div>
        </div>
        <div class="row g-3 mb-4">
            <div class="col-sm-6">
                <label class="form-label">Senha</label>
                <input type="password" name="senha" class="form-control" minlength="6" maxlength="100" required>
                <div class="form-text">Mínimo de 6 caracteres.</div>
            </div>
            <div class="col-sm-6">
                <label class="form-label">Confirmar senha</label>
                <input type="password" name="confirmacao" class="form-control" minlength="6" maxlength="100" required>
            </div>
        </div>
        <button type="submit" class="btn btn-primary w-100 py-2">Criar conta</button>
    </form>

    <div class="text-center small mt-4 text-secondary">
        Já tem uma conta? <a href="<%= Url.to(request, "/login") %>" class="fw-semibold text-decoration-none">Entrar</a>
    </div>
</div>
<%@ include file="/WEB-INF/views/_scripts.jspf" %>
</body>
</html>
