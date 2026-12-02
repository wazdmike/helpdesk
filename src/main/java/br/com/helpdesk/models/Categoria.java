package br.com.helpdesk.models;

import java.sql.SQLException;
import java.util.List;
import br.com.helpdesk.database.DBQuery;
import br.com.helpdesk.database.RowMapper;
import br.com.helpdesk.dto.CategoriaDTO;

public final class Categoria {

    private static final RowMapper<CategoriaDTO> MAPPER = rs -> {
        CategoriaDTO c = new CategoriaDTO();
        c.setId(rs.getInt("id"));
        c.setNome(rs.getString("nome"));
        c.setDescricao(rs.getString("descricao"));
        c.setSlaHoras(rs.getInt("sla_horas"));
        return c;
    };

    private Categoria() {}

    public static List<CategoriaDTO> all() throws SQLException {
        return new DBQuery("categorias", "id, nome, descricao, sla_horas")
                .orderBy("nome", "ASC")
                .select(MAPPER);
    }
}
