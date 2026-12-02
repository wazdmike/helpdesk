package br.com.helpdesk.enums;

public enum Perfil implements Rotulavel {

    USUARIO("Usuário", "secondary"),
    TECNICO("Técnico", "warning"),
    ADMIN("Administrador", "danger");

    private final String rotulo;
    private final String cor;

    Perfil(String rotulo, String cor) {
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

    public boolean isEquipe() {
        return this != USUARIO;
    }

    public static Perfil parse(String valor) {
        return Rotulavel.parse(Perfil.class, valor);
    }
}
