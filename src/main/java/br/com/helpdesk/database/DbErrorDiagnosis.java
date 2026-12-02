package br.com.helpdesk.database;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import br.com.helpdesk.utils.Config;

public final class DbErrorDiagnosis {

    public enum Kind {
        SERVICE_DOWN,
        BAD_CREDENTIALS,
        UNKNOWN_DATABASE,
        MISSING_TABLES,
        DRIVER_MISSING,
        UNKNOWN
    }

    private static final int MAX_TECHNICAL_LENGTH = 1500;

    private final Kind kind;
    private final String title;
    private final String explanation;
    private final List<String> steps;
    private final String technical;
    private final String connectionName;
    private final String driver;
    private final String host;
    private final int port;
    private final String user;
    private final String dbName;

    private DbErrorDiagnosis(Kind kind, String title, String explanation, List<String> steps, String technical,
                             String connectionName, String driver, String host, int port, String user, String dbName) {
        this.kind = kind;
        this.title = title;
        this.explanation = explanation;
        this.steps = Collections.unmodifiableList(steps);
        this.technical = technical;
        this.connectionName = connectionName;
        this.driver = driver;
        this.host = host;
        this.port = port;
        this.user = user;
        this.dbName = dbName;
    }

    public static DbErrorDiagnosis from(Throwable error) {
        StringBuilder chain = new StringBuilder();
        Throwable current = error;
        int depth = 0;
        while (current != null && depth < 10) {
            String msg = current.getMessage();
            String line = (msg == null || msg.isBlank()) ? current.getClass().getName() : msg.trim();
            if (chain.indexOf(line) < 0) {
                if (chain.length() > 0) {
                    chain.append("\n\u2192 ");
                }
                chain.append(line);
            }
            current = current.getCause() == current ? null : current.getCause();
            depth++;
        }
        return fromMessage(chain.toString());
    }

    public static DbErrorDiagnosis fromMessage(String message) {
        String technical = (message == null || message.isBlank())
                ? "Falha inesperada na conexão com o banco de dados."
                : message.trim();
        if (technical.length() > MAX_TECHNICAL_LENGTH) {
            technical = technical.substring(0, MAX_TECHNICAL_LENGTH) + "...";
        }

        String connName = Config.getString("database.default", "mysql").trim();
        if (connName.isEmpty()) {
            connName = "mysql";
        }
        String prefix = "database.connections." + connName;
        String driver = normalizeDriver(Config.getString(prefix + ".driver", connName));
        String host = Config.getString(prefix + ".host", "127.0.0.1");
        int port = Config.getInt(prefix + ".port", defaultPort(driver));
        String user = Config.getString(prefix + ".user", "");
        String dbName = Config.getString(prefix + ".dbname", "helpdesk_db");

        String text = technical.toLowerCase(Locale.ROOT);
        Kind kind = detectKind(text);

        String title;
        String explanation;
        List<String> steps = new ArrayList<>();
        String cfg = "`WEB-INF/etc/config.json` (`" + prefix + "`)";

        switch (kind) {
            case SERVICE_DOWN -> {
                title = "O servidor de banco de dados está desligado ou inacessível";
                explanation = "A aplicação tentou conectar em " + host + ":" + port + " (" + label(driver)
                        + "), mas nada respondeu. O mais comum é o serviço do banco estar parado; também pode estar "
                        + "rodando em outra porta/endereço ou ser bloqueado por firewall.";
                steps.add("Inicie o serviço do banco de dados. " + startCommands(driver));
                if (!"sqlite".equals(driver)) {
                    steps.add("Confirme que ele está escutando na porta " + port + ": `netstat -an | findstr :" + port
                            + "` (Windows) ou `ss -ltn | grep " + port + "` (Linux).");
                }
                steps.add("Se o banco usa outro host ou porta, corrija em " + cfg + ".");
                steps.add("Com o serviço no ar, clique em **Tentar reconectar**. Não é preciso reiniciar o Tomcat.");
            }
            case BAD_CREDENTIALS -> {
                title = "Usuário ou senha do banco de dados incorretos";
                explanation = "O servidor de banco está no ar, mas recusou o login do usuário '" + user + "'.";
                steps.add("Confira o usuário e a senha em " + cfg + ".");
                steps.add("Teste o mesmo login fora da aplicação: " + loginTest(driver, host, port, user) + ".");
                steps.add("Garanta que o usuário `" + user + "` tem permissão no banco `" + dbName + "`. "
                        + grantHint(driver, user, dbName));
                steps.add("Corrija o que for necessário e clique em **Tentar reconectar**.");
            }
            case UNKNOWN_DATABASE -> {
                title = "O banco de dados '" + dbName + "' não existe";
                explanation = "A conexão com o servidor funcionou, mas o banco '" + dbName
                        + "' não foi encontrado nele e não pôde ser criado automaticamente.";
                steps.add("Crie o banco manualmente. " + createDbHint(driver, dbName));
                steps.add("Ou deixe a aplicação criar sozinha: mantenha `database.auto_provision` como `true` em "
                        + "`WEB-INF/etc/config.json` e use um usuário com permissão de CREATE DATABASE.");
                steps.add("Se o nome do banco estiver errado, ajuste `dbname` em " + cfg + ".");
                steps.add("Clique em **Tentar reconectar**.");
            }
            case MISSING_TABLES -> {
                title = "As tabelas do sistema não existem no banco '" + dbName + "'";
                explanation = "O banco existe, mas as tabelas necessárias (usuarios, categorias, chamados, "
                        + "chamado_interacoes) não foram criadas ou o script de criação falhou.";
                steps.add("Execute o script `WEB-INF/etc/script.sql` no banco `" + dbName + "`.");
                steps.add("Ou habilite `database.auto_provision` (`true`) em `WEB-INF/etc/config.json` para a aplicação "
                        + "criar as tabelas sozinha. O usuário `" + user + "` precisa de permissão de CREATE TABLE.");
                steps.add("Clique em **Tentar reconectar**.");
            }
            case DRIVER_MISSING -> {
                title = "Driver JDBC do banco de dados não encontrado";
                explanation = "A aplicação não achou o driver necessário para falar com o banco (" + label(driver) + ").";
                steps.add("Verifique se o JAR do driver existe em `WEB-INF/lib` (ex.: mysql-connector-j, "
                        + "postgresql, sqlite-jdbc).");
                steps.add("No Eclipse: botão direito no servidor > **Clean...**, depois publique o projeto de novo.");
                steps.add("Confira se o valor de `driver` em " + cfg + " é um dos suportados: "
                        + "`mysql`, `pgsql`, `sqlserver` ou `sqlite`.");
            }
            default -> {
                title = "Falha ao acessar o banco de dados";
                explanation = "Ocorreu um erro de banco de dados que não se encaixa nos casos mais comuns. "
                        + "A mensagem técnica abaixo indica o motivo.";
                steps.add("Leia a mensagem técnica abaixo e o log do Tomcat (`logs/catalina.out` ou o console do Eclipse).");
                steps.add("Confirme que o serviço do banco está rodando e que " + cfg + " está correto.");
                steps.add("Corrija o problema e clique em **Tentar reconectar**.");
            }
        }

        return new DbErrorDiagnosis(kind, title, explanation, steps, technical, connName, driver, host, port, user, dbName);
    }

    private static Kind detectKind(String t) {
        if (t.contains("driver jdbc não encontrado") || t.contains("classnotfoundexception")
                || t.contains("no suitable driver") || t.contains("noclassdeffounderror")) {
            return Kind.DRIVER_MISSING;
        }
        if (t.contains("access denied") || t.contains("authentication failed") || t.contains("login failed")
                || t.contains("credenciais inválidas") || t.contains("password authentication")) {
            return Kind.BAD_CREDENTIALS;
        }
        if (t.contains("unknown database") || t.contains("não existe no servidor")
                || (t.contains("database") && t.contains("does not exist"))
                || t.contains("cannot open database")) {
            return Kind.UNKNOWN_DATABASE;
        }
        if (t.contains("tabelas ausentes") || t.contains("falha ao provisionar")
                || t.contains("script sql não encontrado")
                || (t.contains("table") && (t.contains("doesn't exist") || t.contains("does not exist")))
                || t.contains("no such table")) {
            return Kind.MISSING_TABLES;
        }
        if (t.contains("communications link failure") || t.contains("connection refused")
                || t.contains("connect timed out") || t.contains("the connection to the host")
                || t.contains("inacessível") || t.contains("unknownhostexception")
                || t.contains("no route to host") || t.contains("connectexception")
                || t.contains("tcp/ip connection")) {
            return Kind.SERVICE_DOWN;
        }
        return Kind.UNKNOWN;
    }

    private static String label(String driver) {
        return switch (driver) {
            case "pgsql" -> "PostgreSQL";
            case "sqlserver" -> "SQL Server";
            case "sqlite" -> "SQLite";
            default -> "MySQL/MariaDB";
        };
    }

    private static String startCommands(String driver) {
        return switch (driver) {
            case "pgsql" -> "Windows: abra `services.msc` e inicie o serviço do PostgreSQL. "
                    + "Linux: `sudo systemctl start postgresql`. Docker: `docker start <nome-do-container>`.";
            case "sqlserver" -> "Windows: `net start MSSQLSERVER` (ou inicie pelo `services.msc`). "
                    + "Linux: `sudo systemctl start mssql-server`. Docker: `docker start <nome-do-container>`.";
            case "sqlite" -> "O SQLite não usa serviço; verifique se o caminho do arquivo em `dbname` está correto e acessível.";
            default -> "XAMPP/WAMP/Laragon: clique em **Start** no MySQL. Windows: `net start MySQL80` "
                    + "(ou pelo `services.msc`). Linux: `sudo systemctl start mysql` (ou `mariadb`). "
                    + "Docker: `docker start <nome-do-container>`.";
        };
    }

    private static String loginTest(String driver, String host, int port, String user) {
        return switch (driver) {
            case "pgsql" -> "`psql -h " + host + " -p " + port + " -U " + user + "`";
            case "sqlserver" -> "`sqlcmd -S " + host + "," + port + " -U " + user + "`";
            default -> "`mysql -h " + host + " -P " + port + " -u " + user + " -p`";
        };
    }

    private static String grantHint(String driver, String user, String dbName) {
        return switch (driver) {
            case "pgsql" -> "Ex.: `GRANT ALL PRIVILEGES ON DATABASE " + dbName + " TO " + user + ";`";
            case "sqlserver" -> "Ex.: associe o usuário ao banco `" + dbName + "` com a role `db_owner`.";
            default -> "Ex.: `GRANT ALL PRIVILEGES ON " + dbName + ".* TO '" + user + "'@'localhost';`";
        };
    }

    private static String createDbHint(String driver, String dbName) {
        return switch (driver) {
            case "pgsql" -> "Ex.: `CREATE DATABASE " + dbName + ";`";
            case "sqlserver" -> "Ex.: `CREATE DATABASE " + dbName + ";`";
            default -> "Ex.: `CREATE DATABASE " + dbName + " CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;`";
        };
    }

    private static String normalizeDriver(String raw) {
        if (raw == null) return "mysql";
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "mariadb" -> "mysql";
            case "postgres", "postgresql" -> "pgsql";
            case "mssql" -> "sqlserver";
            default -> raw.trim().toLowerCase(Locale.ROOT);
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

    public Kind getKind() { return kind; }
    public String getTitle() { return title; }
    public String getExplanation() { return explanation; }
    public List<String> getSteps() { return steps; }
    public String getTechnical() { return technical; }
    public String getConnectionName() { return connectionName; }
    public String getDriver() { return driver; }
    public String getDriverLabel() { return label(driver); }
    public String getHost() { return host; }
    public int getPort() { return port; }
    public String getUser() { return user; }
    public String getDbName() { return dbName; }
}
