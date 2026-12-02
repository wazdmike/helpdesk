<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<% String pageTitle = "Usuários"; %>
<%@ include file="/WEB-INF/views/_header.jspf" %>
<%
    List<UsuarioDTO> usuarios = (List<UsuarioDTO>) request.getAttribute("usuarios");
    String busca = (String) request.getAttribute("busca");
    Perfil perfilFiltro = (Perfil) request.getAttribute("perfilFiltro");
%>
<div class="page-header">
    <div>
        <h1>Usuários</h1>
        <p class="subtitle"><%= usuarios.size() %> cadastrado(s)</p>
    </div>
</div>

<form method="get" action="<%= Url.to(request, "/usuarios") %>" class="card filter-bar reveal reveal-1">
    <div class="row g-2">
        <div class="col-md-5">
            <div class="input-icon">
                <i class="bi bi-search"></i>
                <input type="text" name="q" class="form-control" placeholder="Buscar por nome ou e-mail..."
                       value="<%= Sanitize.html(busca) %>">
            </div>
        </div>
        <div class="col-md-4">
            <select name="perfil" class="form-select">
                <option value="">Todos os perfis</option>
                <% for (Perfil p : Perfil.values()) { %>
                    <option value="<%= p.name() %>" <%= p == perfilFiltro ? "selected" : "" %>><%= p.getRotulo() %></option>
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
        <table class="table table-modern table-hover align-middle">
            <thead>
                <tr>
                    <th>Usuário</th>
                    <th>Telefone</th>
                    <th>Perfil</th>
                    <th>Status</th>
                    <th>Cadastro</th>
                    <th class="text-end">Ações</th>
                </tr>
            </thead>
            <tbody>
            <% if (usuarios.isEmpty()) { %>
                <tr>
                    <td colspan="6"><div class="empty-state"><i class="bi bi-people"></i>Nenhum usuário encontrado.</div></td>
                </tr>
            <% } else {
                for (UsuarioDTO u : usuarios) {
                    boolean souEu = u.getId() == navUser.getId(); %>
                <tr>
                    <td>
                        <div class="d-flex align-items-center gap-3">
                            <span class="avatar avatar-sm"><%= Sanitize.html(u.getIniciais()) %></span>
                            <div class="lh-sm">
                                <div class="fw-medium">
                                    <%= Sanitize.html(u.getNome()) %>
                                    <% if (souEu) { %><span class="badge text-bg-light border ms-1">você</span><% } %>
                                </div>
                                <div class="text-secondary small"><%= Sanitize.html(u.getEmail()) %></div>
                            </div>
                        </div>
                    </td>
                    <td><%= Sanitize.html(u.getTelefone()) %></td>
                    <td><span class="<%= u.getPerfil().getBadgeClass() %>"><%= u.getPerfil().getRotulo() %></span></td>
                    <td>
                        <% if (u.isAtivo()) { %>
                            <span class="badge rounded-pill bg-success-subtle text-success-emphasis">Ativo</span>
                        <% } else { %>
                            <span class="badge rounded-pill bg-secondary-subtle text-secondary-emphasis">Inativo</span>
                        <% } %>
                    </td>
                    <td class="text-secondary small"><%= Formato.dataHora(u.getCriadoEm()) %></td>
                    <td class="text-end text-nowrap">
                        <a class="btn btn-sm btn-outline-primary" href="<%= Url.to(request, "/usuarios/editar?id=" + u.getId()) %>">
                            <i class="bi bi-pencil-square me-1"></i>Editar
                        </a>
                        <% if (!souEu) { %>
                            <button type="button" class="btn btn-sm btn-outline-danger" data-bs-toggle="modal" data-bs-target="#modalExcluir"
                                    data-id="<%= u.getId() %>" data-nome="<%= Sanitize.html(u.getNome()) %>">
                                <i class="bi bi-trash3"></i>
                            </button>
                        <% } %>
                    </td>
                </tr>
            <% } } %>
            </tbody>
        </table>
    </div>
</div>

<div class="modal fade" id="modalExcluir" tabindex="-1" aria-hidden="true">
    <div class="modal-dialog modal-dialog-centered">
        <div class="modal-content">
            <form method="post" action="<%= Url.to(request, "/usuarios/excluir") %>">
                <input type="hidden" name="id" id="excluirId">
                <div class="modal-body p-4 text-center">
                    <span class="stat-icon danger mx-auto mb-3"><i class="bi bi-trash3"></i></span>
                    <h2 class="h5 fw-bold">Excluir usuário?</h2>
                    <p class="text-secondary mb-0">
                        Você vai excluir <strong id="excluirNome"></strong>. Esta ação não pode ser desfeita.
                    </p>
                </div>
                <div class="modal-footer border-0 justify-content-center gap-2 pb-4">
                    <button type="button" class="btn btn-light" data-bs-dismiss="modal">Cancelar</button>
                    <button type="submit" class="btn btn-danger">Excluir</button>
                </div>
            </form>
        </div>
    </div>
</div>
<script>
    document.getElementById('modalExcluir').addEventListener('show.bs.modal', function (ev) {
        var origem = ev.relatedTarget;
        document.getElementById('excluirId').value = origem.getAttribute('data-id');
        document.getElementById('excluirNome').textContent = origem.getAttribute('data-nome');
    });
</script>
<%@ include file="/WEB-INF/views/_footer.jspf" %>
