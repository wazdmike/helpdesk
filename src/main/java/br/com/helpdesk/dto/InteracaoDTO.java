package br.com.helpdesk.dto;

import br.com.helpdesk.enums.Perfil;
import java.time.LocalDateTime;

public class InteracaoDTO {

    private int id;
    private String autorNome;
    private Perfil autorPerfil;
    private String mensagem;
    private LocalDateTime criadoEm;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getAutorNome() {
        return autorNome;
    }

    public void setAutorNome(String autorNome) {
        this.autorNome = autorNome;
    }

    public Perfil getAutorPerfil() {
        return autorPerfil;
    }

    public void setAutorPerfil(Perfil autorPerfil) {
        this.autorPerfil = autorPerfil;
    }

    public String getMensagem() {
        return mensagem;
    }

    public void setMensagem(String mensagem) {
        this.mensagem = mensagem;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public void setCriadoEm(LocalDateTime criadoEm) {
        this.criadoEm = criadoEm;
    }
}
