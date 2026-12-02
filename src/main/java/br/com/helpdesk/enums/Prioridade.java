package br.com.helpdesk.enums;

public enum Prioridade implements Rotulavel {

    BAIXA("Baixa", "secondary"),
    MEDIA("Média", "info"),
    ALTA("Alta", "warning"),
    URGENTE("Urgente", "danger");

    private final String rotulo;
    private final String cor;

    Prioridade(String rotulo, String cor) {
        this.rotulo = rotulo;
        this.cor = cor;
    }

    @Override
    public String getRotulo() {
        return rotulo;
    }

    @Override
    public String getCor() {
        return cor;
    }

    public static Prioridade parse(String valor) {
        return Rotulavel.parse(Prioridade.class, valor);
    }
}
