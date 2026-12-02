package br.com.helpdesk.mail;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import br.com.helpdesk.utils.Config;

final class Outbox {

    private Outbox() {}

    static boolean deliver(String channel, String label, String entry) {
        if (!Config.getBoolean(channel + ".enabled", true)) {
            return false;
        }
        String line = "[" + LocalDateTime.now() + "] " + entry + System.lineSeparator();

        if (Config.getBoolean(channel + ".simulate_in_dev", true)) {
            System.out.println("[SIMULACAO " + label + "] " + line.trim());
            append(channel + "-sim.log", line);
        } else {
            append(channel + "-queue.log", line);
        }
        return true;
    }

    private static void append(String fileName, String content) {
        try {
            Path logPath = Paths.get(Config.getString("paths.storage", "WEB-INF/storage"), fileName);
            Files.createDirectories(logPath.getParent());
            Files.write(logPath, content.getBytes(StandardCharsets.UTF_8),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException | RuntimeException ignored) {} // para simular log
    }
}
