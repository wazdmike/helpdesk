<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ page import="br.com.helpdesk.utils.Url" %>
<%
    Integer statusAttr = (Integer) request.getAttribute("errorStatus");
    int statusCode = statusAttr != null ? statusAttr : response.getStatus();
    String tituloAttr = (String) request.getAttribute("errorTitle");
    String textoAttr = (String) request.getAttribute("errorMessage");

    String pageTitle = "Erro " + statusCode;
    String codigoErro = String.valueOf(statusCode);
    String classeErro = "error-generic";
    String tituloErro = (tituloAttr == null || tituloAttr.isBlank()) ? "Ocorreu um erro" : tituloAttr;
    String textoErro = (textoAttr == null || textoAttr.isBlank())
            ? "Não foi possível concluir a operação solicitada." : textoAttr;
    String[][] acoesErro = {
        {"Ir para o painel", Url.to(request, "/dashboard"), "btn-primary"},
        {"Voltar ao login", Url.to(request, "/login"), "btn-outline-secondary"}
    };
%>
<%@ include file="/WEB-INF/views/_erro.jspf" %>
