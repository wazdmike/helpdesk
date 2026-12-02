package br.com.helpdesk.enums;

import java.util.Locale;

public interface Rotulavel {

    String getRotulo();

    String getCor();

    default String getBadgeClass() {
        return "badge rounded-pill bg-" + getCor() + "-subtle text-" + getCor() + "-emphasis";
    }

    static <E extends Enum<E>> E parse(Class<E> tipo, String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(tipo, valor.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
