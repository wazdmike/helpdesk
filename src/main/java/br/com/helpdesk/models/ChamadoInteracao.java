package br.com.helpdesk.models;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import br.com.helpdesk.database.DBQuery;
import br.com.helpdesk.database.RowMapper;
import br.com.helpdesk.database.Rows;
import br.com.helpdesk.dto.InteracaoDTO;
import br.com.helpdesk.enums.Perfil;
import br.com.helpdesk.utils.Sanitize;

public final class ChamadoInteracao {

    private static final RowMapper<InteracaoDTO> MAPPER = rs -> {
        InteracaoDTO i = new InteracaoDTO();
        i.setId(rs.getInt("id"));
        i.setAutorNome(rs.getString("autor_nome"));
        i.setAutorPerfil(Perfil.parse(rs.getString("autor_perfil")));
        i.setMensagem(rs.getString("mensagem"));
        i.setCriadoEm(Rows.dateTime(rs, "criado_em"));
        return i;
    };

    private ChamadoInteracao() {}

    public static List<InteracaoDTO> listByChamado(int chamadoId) throws SQLException {
        return new DBQuery("chamado_interacoes i",
                "i.id, i.mensagem, i.criado_em, u.nome AS autor_nome, u.perfil AS autor_perfil")
                .join("INNER JOIN", "usuarios u", "u.id", "=", "i.autor_id")
                .where("i.chamado_id", "=", chamadoId)
                .orderBy("i.criado_em", "ASC")
                .select(MAPPER);
    }

    public static long add(int chamadoId, int autorId, String mensagem) throws SQLException {
        String cleanMsg = Sanitize.text(mensagem);
        if (chamadoId <= 0 || autorId <= 0 || cleanMsg.isBlank()) {
            throw new IllegalArgumentException("Chamado, autor e mensagem são obrigatórios.");
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("chamado_id", chamadoId);
        data.put("autor_id", autorId);
        data.put("mensagem", cleanMsg);
        return new DBQuery("chamado_interacoes").insert(data);
    }
}
