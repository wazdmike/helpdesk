package br.com.helpdesk.enums;

public enum StatusChamado implements Rotulavel {

    ABERTO("Aberto", "danger"),
    EM_ANDAMENTO("Em andamento", "primary"),
    AGUARDANDO_USUARIO("Aguardando usuário", "warning"),
    RESOLVIDO("Resolvido", "success"),
    FECHADO("Fechado", "secondary");

    private final String rotulo;
    private final String cor;

    StatusChamado(String rotulo, String cor) {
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

    public boolean isEmAtendimento() {
        return this == EM_ANDAMENTO || this == AGUARDANDO_USUARIO;
    }

    public boolean isEncerrado() {
        return this == RESOLVIDO || this == FECHADO;
    }

    public static StatusChamado parse(String valor) {
        return Rotulavel.parse(StatusChamado.class, valor);
    }
}
