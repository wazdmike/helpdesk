package br.com.helpdesk.mail;

public final class Mail {

    private Mail() {}

    public static boolean send(String to, String subject, String body) {
        if (to == null || to.isBlank()) {
            return false;
        }
        return Outbox.deliver("mail", "EMAIL",
                "PARA: " + to.trim()
                        + " | ASSUNTO: " + (subject == null ? "" : subject)
                        + " | MENSAGEM: " + (body == null ? "" : body));
    }
}
