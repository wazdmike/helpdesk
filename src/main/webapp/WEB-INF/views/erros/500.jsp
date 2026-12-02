<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ page import="br.com.helpdesk.utils.Url" %>
<%
    String pageTitle = "500 - Erro interno do servidor";
    String codigoErro = "500";
    String classeErro = "error-500";
    String tituloErro = "Erro interno do servidor";
    String textoErro = "Ocorreu uma falha inesperada durante o processamento da sua solicitação.";
    String[][] acoesErro = {
        {"Voltar ao painel", Url.to(request, "/dashboard"), "btn-primary"}
    };
%>
<%@ include file="/WEB-INF/views/_erro.jspf" %>
