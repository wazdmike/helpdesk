package br.com.helpdesk.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import br.com.helpdesk.utils.Config;

public final class DBConnection {

    private static final Map<String, Connection> INSTANCES = new ConcurrentHashMap<>();

    private DBConnection() {}

    private record Settings(String driver, String host, int port, String dbName, String user, String password) {

        static Settings of(String connectionName) {
            String prefix = "database.connections." + connectionName;
            String driver = normalizeDriver(Config.getString(prefix + ".driver", connectionName));
            return new Settings(
                    driver,
                    Config.getString(prefix + ".host", "127.0.0.1"),
                    Config.getInt(prefix + ".port", defaultPort(driver)),
                    Config.getString(prefix + ".dbname", "helpdesk_db"),
                    Config.getString(prefix + ".user", ""),
                    Config.getString(prefix + ".password", ""));
        }
    }

    public static Connection getStaticConnection() throws SQLException {
        String name = Config.getString("database.default", "mysql").trim();
        if (name.isEmpty()) {
            name = "mysql";
        }
        Connection existing = INSTANCES.get(name);
        if (existing != null) {
            try {
                if (!existing.isClosed() && existing.isValid(2)) {
                    return existing;
                }
            } catch (SQLException ignored) {
            }
            INSTANCES.remove(name);
        }

        Connection fresh = createConnection(name);
        INSTANCES.put(name, fresh);
        return fresh;
    }

    public static Connection createConnection(String connectionName) throws SQLException {
        Settings s = Settings.of(connectionName);
        loadDriver(s.driver());
        String url = databaseUrl(s);
        try {
            return "sqlite".equals(s.driver())
                    ? DriverManager.getConnection(url)
                    : DriverManager.getConnection(url, s.user(), s.password());
        } catch (SQLException e) {
            throw new SQLException(diagnose(s, e), e);
        }
    }

    public static Connection createServerConnection(String connectionName) throws SQLException {
        Settings s = Settings.of(connectionName);
        loadDriver(s.driver());
        String url = switch (s.driver()) {
            case "pgsql" -> "jdbc:postgresql://" + s.host() + ":" + s.port() + "/postgres";
            case "sqlserver" -> "jdbc:sqlserver://" + s.host() + ":" + s.port() + ";encrypt=false";
            default -> "jdbc:mysql://" + s.host() + ":" + s.port() + "/" + mysqlParams();
        };
        return DriverManager.getConnection(url, s.user(), s.password());
    }

    public static void closeAll() {
        for (Connection conn : INSTANCES.values()) {
            try {
                if (conn != null && !conn.isClosed()) {
                    conn.close();
                }
            } catch (SQLException ignored) {
            }
        }
        INSTANCES.clear();
    }

    private static void loadDriver(String driver) throws SQLException {
        String className = switch (driver) {
            case "pgsql" -> "org.postgresql.Driver";
            case "sqlserver" -> "com.microsoft.sqlserver.jdbc.SQLServerDriver";
            case "sqlite" -> "org.sqlite.JDBC";
            default -> "com.mysql.cj.jdbc.Driver";
        };
        try {
            Class.forName(className);
        } catch (ClassNotFoundException e) {
            throw new SQLException("Driver JDBC não encontrado (" + className + "). "
                    + "Verifique o JAR do driver em WEB-INF/lib.", e);
        }
    }

    private static String databaseUrl(Settings s) {
        return switch (s.driver()) {
            case "pgsql" -> "jdbc:postgresql://" + s.host() + ":" + s.port() + "/" + s.dbName();
            case "sqlserver" -> "jdbc:sqlserver://" + s.host() + ":" + s.port()
                    + ";databaseName=" + s.dbName() + ";encrypt=false";
            case "sqlite" -> "jdbc:sqlite:" + s.dbName();
            default -> "jdbc:mysql://" + s.host() + ":" + s.port() + "/" + s.dbName() + mysqlParams();
        };
    }

    private static String mysqlParams() {
        return "?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=UTF-8"
                + "&serverTimezone=America/Sao_Paulo";
    }

    private static String normalizeDriver(String raw) {
        if (raw == null) return "mysql";
        return switch (raw.trim().toLowerCase()) {
            case "mariadb" -> "mysql";
            case "postgres", "postgresql" -> "pgsql";
            case "mssql" -> "sqlserver";
            default -> raw.trim().toLowerCase();
        };
    }

    private static int defaultPort(String driver) {
        return switch (driver) {
            case "pgsql" -> 5432;
            case "sqlserver" -> 1433;
            case "sqlite" -> 0;
            default -> 3306;
        };
    }

    private static String diagnose(Settings s, SQLException e) {
        String msg = e.getMessage() != null ? e.getMessage().toLowerCase() : "";
        if (msg.contains("unknown database") || (msg.contains("database") && msg.contains("does not exist"))) {
            return "Banco de dados '" + s.dbName() + "' não existe no servidor " + s.driver() + ".";
        }
        if (msg.contains("access denied") || msg.contains("authentication failed") || msg.contains("login failed")) {
            return "Credenciais inválidas para o banco '" + s.dbName() + "'. Confira usuário e senha em WEB-INF/etc/config.json.";
        }
        if (msg.contains("communications link failure") || msg.contains("connection refused")
                || msg.contains("connect timed out") || msg.contains("the connection to the host")) {
            return "Servidor de banco (" + s.driver() + ") inacessível em " + s.host() + ":" + s.port() + ". Verifique se o serviço está ligado.";
        }
        return "Falha de conexão JDBC (" + s.driver() + " -> " + s.host() + ":" + s.port() + "/" + s.dbName() + "): " + e.getMessage();
    }
}
