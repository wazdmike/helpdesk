<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="br.com.helpdesk.utils.Url" %>
<%
    String pageTitle = "403 - Acesso proibido";
    String codigoErro = "403";
    String classeErro = "error-403";
    String tituloErro = "Acesso proibido";
    String textoErro = "Seu perfil de usuário não tem permissão para visualizar este recurso.";
    String[][] acoesErro = {
        {"Voltar ao painel", Url.to(request, "/dashboard"), "btn-primary"},
        {"Meus chamados", Url.to(request, "/chamados"), "btn-outline-secondary"}
    };
%>
<%@ include file="/WEB-INF/views/_erro.jspf" %>
