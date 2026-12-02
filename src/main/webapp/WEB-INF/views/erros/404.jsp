<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="br.com.helpdesk.utils.Url" %>
<%
    String pageTitle = "404 - Página não encontrada";
    String codigoErro = "404";
    String classeErro = "error-404";
    String tituloErro = "Página não encontrada";
    String textoErro = "O recurso que você tentou acessar não existe ou foi movido.";
    String[][] acoesErro = {
        {"Painel", Url.to(request, "/dashboard"), "btn-primary"},
        {"Chamados", Url.to(request, "/chamados"), "btn-outline-secondary"}
    };
%>
<%@ include file="/WEB-INF/views/_erro.jspf" %>
