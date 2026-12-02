<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<% String pageTitle = "Editar usuário"; %>
<%@ include file="/WEB-INF/views/_header.jspf" %>
<%
    UsuarioDTO u = (UsuarioDTO) request.getAttribute("usuarioEdit");
    boolean editandoSi = Boolean.TRUE.equals(request.getAttribute("editandoSi"));
    String errorMsg = (String) request.getAttribute("error");
%>
<div class="page-header">
    <div>
        <h1>Editar usuário</h1>
        <p class="subtitle">Cadastrado em <%= Formato.dataHora(u.getCriadoEm()) %></p>
    </div>
    <a href="<%= Url.to(request, "/usuarios") %>" class="btn btn-outline-secondary">
        <i class="bi bi-arrow-left me-1"></i>Voltar
    </a>
</div>

<div class="row">
    <div class="col-lg-7">
        <div class="card reveal reveal-1">
            <div class="card-body p-4">
                <% if (errorMsg != null && !errorMsg.isBlank()) { %>
                    <div class="alert alert-danger py-2 small d-flex align-items-center gap-2">
                        <i class="bi bi-exclamation-triangle-fill"></i><%= Sanitize.html(errorMsg) %>
                    </div>
                <% } %>

                <form method="post" action="<%= Url.to(request, "/usuarios/editar") %>">
                    <input type="hidden" name="id" value="<%= u.getId() %>">

                    <div class="mb-3">
                        <label class="form-label">Nome completo</label>
                        <input type="text" name="nome" class="form-control" maxlength="120" required
                               value="<%= Sanitize.html(u.getNome()) %>">
                    </div>
                    <div class="row g-3 mb-3">
                        <div class="col-sm-7">
                            <label class="form-label">E-mail</label>
                            <input type="email" name="email" class="form-control" maxlength="120" required
                                   value="<%= Sanitize.html(u.getEmail()) %>">
                        </div>
                        <div class="col-sm-5">
                            <label class="form-label">Telefone</label>
                            <input type="tel" name="telefone" class="form-control" maxlength="30"
                                   value="<%= Sanitize.html(u.getTelefone()) %>">
                        </div>
                    </div>

                    <div class="row g-3 mb-2">
                        <div class="col-sm-6">
                            <label class="form-label">Perfil</label>
                            <select name="perfil" class="form-select" <%= editandoSi ? "disabled" : "" %>>
                                <% for (Perfil p : Perfil.values()) { %>
                                    <option value="<%= p.name() %>" <%= p == u.getPerfil() ? "selected" : "" %>><%= p.getRotulo() %></option>
                                <% } %>
                            </select>
                        </div>
                        <div class="col-sm-6 d-flex align-items-end">
                            <div class="form-check form-switch mb-2">
                                <input class="form-check-input" type="checkbox" role="switch" id="ativo" name="ativo" value="1"
                                       <%= u.isAtivo() ? "checked" : "" %> <%= editandoSi ? "disabled" : "" %>>
                                <label class="form-check-label" for="ativo">Conta ativa</label>
                            </div>
                        </div>
                    </div>
                    <% if (editandoSi) { %>
                        <div class="form-text mb-3">Você não pode alterar o seu próprio perfil nem desativar a sua conta.</div>
                    <% } %>

                    <div class="my-4">
                        <label class="form-label">Nova senha <span class="text-secondary fw-normal">(deixe em branco para manter a atual)</span></label>
                        <input type="password" name="nova_senha" class="form-control" minlength="6" maxlength="100"
                               autocomplete="new-password">
                    </div>

                    <div class="d-flex justify-content-end gap-2">
                        <a href="<%= Url.to(request, "/usuarios") %>" class="btn btn-outline-secondary">Cancelar</a>
                        <button type="submit" class="btn btn-primary">Salvar alterações</button>
                    </div>
                </form>
            </div>
        </div>
    </div>
</div>
<%@ include file="/WEB-INF/views/_footer.jspf" %>
