<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="br.com.helpdesk.utils.Url" %>
<%
    String pageTitle = "401 - Autenticação necessária";
    String codigoErro = "401";
    String classeErro = "error-401";
    String tituloErro = "Autenticação necessária";
    String textoErro = "Você precisa estar conectado ao sistema para acessar esta página.";
    String[][] acoesErro = {
        {"Ir para o login", Url.to(request, "/login"), "btn-primary"},
        {"Painel", Url.to(request, "/dashboard"), "btn-outline-secondary"}
    };
%>
<%@ include file="/WEB-INF/views/_erro.jspf" %>
