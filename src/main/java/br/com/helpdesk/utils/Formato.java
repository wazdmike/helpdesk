package br.com.helpdesk.utils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class Formato {

    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private Formato() {}

    public static String dataHora(LocalDateTime valor) {
        return valor != null ? valor.format(DATA_HORA) : "";
    }

    public static String iniciais(String nome) {
        if (nome == null || nome.isBlank()) {
            return "?";
        }
        String[] partes = nome.trim().split("\\s+");
        String letras = partes[0].substring(0, 1);
        if (partes.length > 1) {
            letras += partes[partes.length - 1].substring(0, 1);
        }
        return letras.toUpperCase();
    }

    public static String primeiroNome(String nome) {
        if (nome == null || nome.isBlank()) {
            return "";
        }
        return nome.trim().split("\\s+")[0];
    }
}
