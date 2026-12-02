package br.com.helpdesk.dto;

import br.com.helpdesk.utils.RequestHelper;
import javax.servlet.http.HttpServletRequest;

public class RegistroForm {

    private String nome;
    private String email;
    private String telefone;
    private String senha;
    private String confirmacao;

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    public String getSenha() {
        return senha;
    }

    public void setSenha(String senha) {
        this.senha = senha;
    }

    public String getConfirmacao() {
        return confirmacao;
    }

    public void setConfirmacao(String confirmacao) {
        this.confirmacao = confirmacao;
    }

    public static RegistroForm fromRequest(HttpServletRequest req) {
        RegistroForm f = new RegistroForm();
        f.nome = RequestHelper.getString(req, "nome", "");
        f.email = RequestHelper.getString(req, "email", "");
        f.telefone = RequestHelper.getString(req, "telefone", "");
        f.senha = RequestHelper.getString(req, "senha", "");
        f.confirmacao = RequestHelper.getString(req, "confirmacao", "");
        return f;
    }
}
