package br.com.helpdesk.dto;

import br.com.helpdesk.enums.Perfil;
import br.com.helpdesk.utils.RequestHelper;
import javax.servlet.http.HttpServletRequest;

public class UsuarioForm {

    private int id;
    private String nome;
    private String email;
    private String telefone;
    private Perfil perfil;
    private boolean ativo;
    private String novaSenha;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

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

    public Perfil getPerfil() {
        return perfil;
    }

    public void setPerfil(Perfil perfil) {
        this.perfil = perfil;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }

    public String getNovaSenha() {
        return novaSenha;
    }

    public void setNovaSenha(String novaSenha) {
        this.novaSenha = novaSenha;
    }

    public static UsuarioForm fromRequest(HttpServletRequest req) {
        UsuarioForm f = new UsuarioForm();
        f.id = RequestHelper.getInt(req, "id", 0);
        f.nome = RequestHelper.getString(req, "nome", "");
        f.email = RequestHelper.getString(req, "email", "");
        f.telefone = RequestHelper.getString(req, "telefone", "");
        f.perfil = Perfil.parse(RequestHelper.getString(req, "perfil", "USUARIO"));
        f.ativo = "1".equals(req.getParameter("ativo"));
        f.novaSenha = RequestHelper.getString(req, "nova_senha", "");
        return f;
    }
}
