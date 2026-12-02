package br.com.helpdesk.dto;

public class EstatisticasDTO {

    private int total;
    private int abertos;
    private int emAndamento;
    private int resolvidos;

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    public int getAbertos() {
        return abertos;
    }

    public void setAbertos(int abertos) {
        this.abertos = abertos;
    }

    public int getEmAndamento() {
        return emAndamento;
    }

    public void setEmAndamento(int emAndamento) {
        this.emAndamento = emAndamento;
    }

    public int getResolvidos() {
        return resolvidos;
    }

    public void setResolvidos(int resolvidos) {
        this.resolvidos = resolvidos;
    }
}
