package br.com.helpdesk.mail;

public final class Sms {

    private Sms() {}

    public static boolean send(String phone, String message) {
        if (phone == null || phone.isBlank()) {
            return false;
        }
        return Outbox.deliver("sms", "SMS",
                "TELEFONE: " + phone.trim() + " | SMS: " + (message == null ? "" : message));
    }
}
