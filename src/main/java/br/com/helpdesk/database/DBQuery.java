package br.com.helpdesk.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class DBQuery {

    private final String table;
    private final String fields;
    private final List<String> joins = new ArrayList<>();
    private final List<String> conditions = new ArrayList<>();
    private final List<Object> bindings = new ArrayList<>();
    private String orderByClause = "";

    public DBQuery(String table) {
        this(table, "*");
    }

    public DBQuery(String table, String fields) {
        this.table = table;
        this.fields = (fields == null || fields.isBlank()) ? "*" : fields;
    }

    public DBQuery where(String column, String operator, Object value) {
        conditions.add(column + " " + operator + " ?");
        bindings.add(value);
        return this;
    }

    public DBQuery whereRaw(String rawSql, Object... values) {
        conditions.add("(" + rawSql + ")");
        for (Object v : values) {
            bindings.add(v);
        }
        return this;
    }

    public DBQuery join(String type, String joinTable, String leftCol, String operator, String rightCol) {
        joins.add(type + " " + joinTable + " ON " + leftCol + " " + operator + " " + rightCol);
        return this;
    }

    public DBQuery orderBy(String column, String direction) {
        String dir = "DESC".equalsIgnoreCase(direction) ? "DESC" : "ASC";
        orderByClause = " ORDER BY " + column + " " + dir;
        return this;
    }

    public <T> List<T> select(RowMapper<T> mapper) throws SQLException {
        try (PreparedStatement ps = prepare(selectSql(fields, ""), bindings, false);
             ResultSet rs = ps.executeQuery()) {
            List<T> rows = new ArrayList<>();
            while (rs.next()) {
                rows.add(mapper.map(rs));
            }
            return rows;
        }
    }

    public <T> T first(RowMapper<T> mapper) throws SQLException {
        try (PreparedStatement ps = prepare(selectSql(fields, " LIMIT 1"), bindings, false);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? mapper.map(rs) : null;
        }
    }

    public long count() throws SQLException {
        try (PreparedStatement ps = prepare(selectSql("COUNT(*)", ""), bindings, false);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        }
    }

    public long insert(Map<String, Object> data) throws SQLException {
        if (data == null || data.isEmpty()) {
            throw new SQLException("Dados para INSERT não podem estar vazios.");
        }
        String placeholders = String.join(", ", java.util.Collections.nCopies(data.size(), "?"));
        String sql = "INSERT INTO " + table + " (" + String.join(", ", data.keySet())
                + ") VALUES (" + placeholders + ")";

        try (PreparedStatement ps = prepare(sql, new ArrayList<>(data.values()), true)) {
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getLong(1) : 0L;
            }
        }
    }

    public int update(Map<String, Object> data) throws SQLException {
        requireCondition("UPDATE");
        if (data == null || data.isEmpty()) {
            throw new SQLException("Dados para UPDATE não podem estar vazios.");
        }
        List<String> sets = new ArrayList<>();
        List<Object> params = new ArrayList<>();
        for (Map.Entry<String, Object> entry : data.entrySet()) {
            sets.add(entry.getKey() + " = ?");
            params.add(entry.getValue());
        }
        params.addAll(bindings);

        String sql = "UPDATE " + table + " SET " + String.join(", ", sets) + whereSql();
        try (PreparedStatement ps = prepare(sql, params, false)) {
            return ps.executeUpdate();
        }
    }

    public int delete() throws SQLException {
        requireCondition("DELETE");
        try (PreparedStatement ps = prepare("DELETE FROM " + table + whereSql(), bindings, false)) {
            return ps.executeUpdate();
        }
    }

    private void requireCondition(String operation) throws SQLException {
        if (conditions.isEmpty()) {
            throw new SQLException("Bloqueio de segurança: " + operation + " sem cláusula WHERE não é permitido.");
        }
    }

    private String whereSql() {
        return conditions.isEmpty() ? "" : " WHERE " + String.join(" AND ", conditions);
    }

    private String selectSql(String columns, String suffix) {
        StringBuilder sql = new StringBuilder("SELECT ").append(columns).append(" FROM ").append(table);
        for (String j : joins) {
            sql.append(' ').append(j);
        }
        return sql.append(whereSql()).append(orderByClause).append(suffix).toString();
    }

    private PreparedStatement prepare(String sql, List<Object> params, boolean returnKeys) throws SQLException {
        DatabaseProvisioner.checkAndProvision();
        Connection conn = DBConnection.getStaticConnection();
        PreparedStatement ps = returnKeys
                ? conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)
                : conn.prepareStatement(sql);
        try {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
        } catch (SQLException e) {
            ps.close();
            throw e;
        }
        return ps;
    }
}
