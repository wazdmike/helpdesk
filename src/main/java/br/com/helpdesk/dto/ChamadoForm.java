package br.com.helpdesk.dto;

import br.com.helpdesk.enums.Prioridade;
import br.com.helpdesk.utils.RequestHelper;
import javax.servlet.http.HttpServletRequest;

public class ChamadoForm {

    private int categoriaId;
    private String titulo;
    private String descricao;
    private Prioridade prioridade;

    public int getCategoriaId() {
        return categoriaId;
    }

    public void setCategoriaId(int categoriaId) {
        this.categoriaId = categoriaId;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public Prioridade getPrioridade() {
        return prioridade;
    }

    public void setPrioridade(Prioridade prioridade) {
        this.prioridade = prioridade;
    }

    public static ChamadoForm fromRequest(HttpServletRequest req) {
        ChamadoForm f = new ChamadoForm();
        f.categoriaId = RequestHelper.getInt(req, "categoria_id", 0);
        f.titulo = RequestHelper.getString(req, "titulo", "");
        f.descricao = RequestHelper.getString(req, "descricao", "");
        f.prioridade = Prioridade.parse(RequestHelper.getString(req, "prioridade", "MEDIA"));
        return f;
    }
}
