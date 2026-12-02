package br.com.helpdesk.database;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import br.com.helpdesk.enums.Perfil;
import br.com.helpdesk.models.Usuario;
import br.com.helpdesk.utils.Config;

public final class DatabaseProvisioner {

    private static final List<String> REQUIRED_TABLES = List.of(
            "usuarios", "categorias", "chamados", "chamado_interacoes");

    private static volatile boolean checkedOk = false;
    private static boolean running = false;

    private DatabaseProvisioner() {}

    public static synchronized void checkAndProvision() throws SQLException {
        if (checkedOk || running) {
            return;
        }
        running = true;
        try {
            ensureProvisioned();
            seedDefaultUsers();
            checkedOk = true;
        } finally {
            running = false;
        }
    }

    private static void ensureProvisioned() throws SQLException {
        boolean autoProvision = Config.getBoolean("database.auto_provision", true);
        String connName = Config.getString("database.default", "mysql");
        String prefix = "database.connections." + connName;
        String driver = Config.getString(prefix + ".driver", connName).toLowerCase();
        String dbName = Config.getString(prefix + ".dbname", "helpdesk_db");

        if (autoProvision && ("mysql".equals(driver) || "mariadb".equals(driver))) {
            try (Connection serverConn = DBConnection.createServerConnection(connName);
                 Statement st = serverConn.createStatement()) {
                st.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + dbName.replace("`", "")
                        + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
            } catch (SQLException ignored) {}
        }

        try (Connection conn = DBConnection.createConnection(connName)) {
            List<String> missing = findMissingTables(conn);
            if (missing.isEmpty()) {
                return;
            }
            if (!autoProvision) {
                throw new SQLException("Tabelas ausentes no banco '" + dbName + "': " + String.join(", ", missing)
                        + ". Execute WEB-INF/etc/script.sql ou habilite database.auto_provision.");
            }
            executeScript(conn);
            List<String> stillMissing = findMissingTables(conn);
            if (!stillMissing.isEmpty()) {
                throw new SQLException("Falha ao provisionar tabelas no banco '" + dbName
                        + "'. Ainda faltam: " + String.join(", ", stillMissing));
            }
        }
    }

    private static void seedDefaultUsers() throws SQLException {
        if (Usuario.count() > 0) {
            return;
        }
        Usuario.create("Admin Teste", "admin@teste.local", "11999990001", "123456", Perfil.ADMIN);
        Usuario.create("Tecnico Teste", "tecnico@teste.local", "11999990002", "123456", Perfil.TECNICO);
        Usuario.create("Usuario Teste", "usuario@teste.local", "11999990003", "123456", Perfil.USUARIO);
    }

    private static List<String> findMissingTables(Connection conn) throws SQLException {
        List<String> missing = new ArrayList<>();
        DatabaseMetaData meta = conn.getMetaData();
        for (String table : REQUIRED_TABLES) {
            if (!tableExists(meta, conn, table) && !tableExists(meta, conn, table.toUpperCase())) {
                missing.add(table);
            }
        }
        return missing;
    }

    private static boolean tableExists(DatabaseMetaData meta, Connection conn, String table) throws SQLException {
        try (ResultSet rs = meta.getTables(conn.getCatalog(), null, table, new String[]{"TABLE"})) {
            return rs.next();
        }
    }

    private static void executeScript(Connection conn) throws SQLException {
        String scriptPath = Config.getString("paths.sql_script", "WEB-INF/etc/script.sql");
        String sqlContent = Config.readResourceText(scriptPath);
        if (sqlContent == null || sqlContent.isBlank()) {
            throw new SQLException("Script SQL não encontrado em '" + scriptPath + "'.");
        }

        try (Statement st = conn.createStatement()) {
            for (String sql : splitSqlStatements(sqlContent)) {
                String upper = sql.toUpperCase();
                if (upper.startsWith("CREATE DATABASE") || upper.startsWith("USE ")) {
                    continue;
                }
                st.execute(sql);
            }
        }
    }

    private static List<String> splitSqlStatements(String rawSql) {
        String withoutComments = rawSql.replaceAll("(?m)^\\s*--.*$", "");
        List<String> result = new ArrayList<>();
        for (String part : withoutComments.split(";")) {
            String clean = part.trim();
            if (!clean.isEmpty()) {
                result.add(clean);
            }
        }
        return result;
    }
}
