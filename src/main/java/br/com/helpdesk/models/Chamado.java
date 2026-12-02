package br.com.helpdesk.models;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import br.com.helpdesk.database.DBQuery;
import br.com.helpdesk.database.RowMapper;
import br.com.helpdesk.database.Rows;
import br.com.helpdesk.dto.ChamadoDTO;
import br.com.helpdesk.dto.ChamadoForm;
import br.com.helpdesk.dto.ChamadoResumoDTO;
import br.com.helpdesk.dto.EstatisticasDTO;
import br.com.helpdesk.dto.UsuarioDTO;
import br.com.helpdesk.enums.Prioridade;
import br.com.helpdesk.enums.StatusChamado;
import br.com.helpdesk.mail.Mail;
import br.com.helpdesk.mail.Sms;
import br.com.helpdesk.utils.CodeGenerator;
import br.com.helpdesk.utils.Sanitize;

public final class Chamado {

    private static final RowMapper<ChamadoResumoDTO> RESUMO = rs -> {
        ChamadoResumoDTO c = new ChamadoResumoDTO();
        c.setId(rs.getInt("id"));
        c.setProtocolo(rs.getString("protocolo"));
        c.setTitulo(rs.getString("titulo"));
        c.setPrioridade(Prioridade.parse(rs.getString("prioridade")));
        c.setStatus(StatusChamado.parse(rs.getString("status")));
        c.setCategoriaNome(rs.getString("categoria_nome"));
        c.setSolicitanteNome(rs.getString("solicitante_nome"));
        c.setAtualizadoEm(Rows.dateTime(rs, "atualizado_em"));
        return c;
    };

    private static final RowMapper<ChamadoDTO> DETALHE = rs -> {
        ChamadoDTO c = new ChamadoDTO();
        c.setId(rs.getInt("id"));
        c.setProtocolo(rs.getString("protocolo"));
        c.setTitulo(rs.getString("titulo"));
        c.setDescricao(rs.getString("descricao"));
        c.setPrioridade(Prioridade.parse(rs.getString("prioridade")));
        c.setStatus(StatusChamado.parse(rs.getString("status")));
        c.setSolucao(rs.getString("solucao"));
        c.setUsuarioId(rs.getInt("usuario_id"));
        c.setTecnicoId(Rows.integer(rs, "tecnico_id"));
        c.setCategoriaNome(rs.getString("categoria_nome"));
        c.setSolicitanteNome(rs.getString("solicitante_nome"));
        c.setSolicitanteEmail(rs.getString("solicitante_email"));
        c.setTecnicoNome(rs.getString("tecnico_nome"));
        c.setCriadoEm(Rows.dateTime(rs, "criado_em"));
        c.setAtualizadoEm(Rows.dateTime(rs, "atualizado_em"));
        return c;
    };

    private Chamado() {}

    public static List<ChamadoResumoDTO> listVisible(UsuarioDTO usuario, StatusChamado status, String busca) throws SQLException {
        DBQuery query = new DBQuery("chamados c",
                "c.id, c.protocolo, c.titulo, c.prioridade, c.status, c.atualizado_em, "
                        + "cat.nome AS categoria_nome, u.nome AS solicitante_nome")
                .join("INNER JOIN", "categorias cat", "cat.id", "=", "c.categoria_id")
                .join("INNER JOIN", "usuarios u", "u.id", "=", "c.usuario_id");

        if (!usuario.getPerfil().isEquipe()) {
            query.where("c.usuario_id", "=", usuario.getId());
        }
        if (status != null) {
            query.where("c.status", "=", status.name());
        }
        if (busca != null && !busca.isBlank()) {
            String like = "%" + busca.trim() + "%";
            query.whereRaw("c.protocolo LIKE ? OR c.titulo LIKE ? OR c.descricao LIKE ?", like, like, like);
        }
        return query.orderBy("c.atualizado_em", "DESC").select(RESUMO);
    }

    public static EstatisticasDTO summaryStats(List<ChamadoResumoDTO> chamados) {
        EstatisticasDTO stats = new EstatisticasDTO();
        stats.setTotal(chamados.size());
        for (ChamadoResumoDTO c : chamados) {
            StatusChamado st = c.getStatus();
            if (st == StatusChamado.ABERTO) {
                stats.setAbertos(stats.getAbertos() + 1);
            } else if (st != null && st.isEmAtendimento()) {
                stats.setEmAndamento(stats.getEmAndamento() + 1);
            } else if (st != null && st.isEncerrado()) {
                stats.setResolvidos(stats.getResolvidos() + 1);
            }
        }
        return stats;
    }

    public static ChamadoDTO findById(int id) throws SQLException {
        if (id <= 0) return null;
        return new DBQuery("chamados c",
                "c.id, c.protocolo, c.titulo, c.descricao, c.prioridade, c.status, c.solucao, "
                        + "c.usuario_id, c.tecnico_id, c.criado_em, c.atualizado_em, "
                        + "cat.nome AS categoria_nome, u.nome AS solicitante_nome, "
                        + "u.email AS solicitante_email, t.nome AS tecnico_nome")
                .join("INNER JOIN", "categorias cat", "cat.id", "=", "c.categoria_id")
                .join("INNER JOIN", "usuarios u", "u.id", "=", "c.usuario_id")
                .join("LEFT JOIN", "usuarios t", "t.id", "=", "c.tecnico_id")
                .where("c.id", "=", id)
                .first(DETALHE);
    }

    public static boolean canAccess(ChamadoDTO chamado, UsuarioDTO usuario) {
        if (chamado == null) return false;
        return usuario.getPerfil().isEquipe() || chamado.getUsuarioId() == usuario.getId();
    }

    public static long create(int usuarioId, ChamadoForm form) throws SQLException {
        String titulo = Sanitize.text(form.getTitulo());
        String descricao = form.getDescricao() != null ? form.getDescricao().trim() : "";
        if (usuarioId <= 0 || form.getCategoriaId() <= 0 || titulo.isBlank() || descricao.isBlank()) {
            throw new IllegalArgumentException("Categoria, título e descrição são obrigatórios.");
        }

        Prioridade prioridade = form.getPrioridade() != null ? form.getPrioridade() : Prioridade.MEDIA;
        String protocolo = CodeGenerator.protocoloChamado();

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("protocolo", protocolo);
        data.put("titulo", titulo);
        data.put("descricao", descricao);
        data.put("prioridade", prioridade.name());
        data.put("status", StatusChamado.ABERTO.name());
        data.put("usuario_id", usuarioId);
        data.put("categoria_id", form.getCategoriaId());

        long novoId = new DBQuery("chamados").insert(data);

        UsuarioDTO autor = Usuario.findById(usuarioId);
        if (autor != null) {
            Mail.send(autor.getEmail(),
                    "Chamado aberto: " + protocolo,
                    "Seu chamado '" + titulo + "' foi registrado com protocolo " + protocolo + ".");
            Sms.send(autor.getTelefone(), "Helpdesk: chamado " + protocolo + " aberto com sucesso.");
        }
        return novoId;
    }

    public static void addResposta(int chamadoId, UsuarioDTO autor, String mensagem, StatusChamado novoStatus) throws SQLException {
        ChamadoDTO chamado = findById(chamadoId);
        if (chamado == null) {
            throw new IllegalArgumentException("Chamado não encontrado.");
        }
        if (!canAccess(chamado, autor)) {
            throw new SecurityException("Sem permissão para responder este chamado.");
        }

        ChamadoInteracao.add(chamadoId, autor.getId(), mensagem);

        Map<String, Object> mudancas = new LinkedHashMap<>();
        if (autor.getPerfil().isEquipe()) {
            if (chamado.getTecnicoId() == null || chamado.getTecnicoId() == 0) {
                mudancas.put("tecnico_id", autor.getId());
            }
            if (novoStatus != null) {
                mudancas.put("status", novoStatus.name());
            } else if (chamado.getStatus() == StatusChamado.ABERTO) {
                mudancas.put("status", StatusChamado.EM_ANDAMENTO.name());
            }
        } else if (chamado.getStatus() == StatusChamado.AGUARDANDO_USUARIO) {
            mudancas.put("status", StatusChamado.EM_ANDAMENTO.name());
        }

        if (!mudancas.isEmpty()) {
            new DBQuery("chamados").where("id", "=", chamadoId).update(mudancas);
        }

        Mail.send(chamado.getSolicitanteEmail(),
                "Nova atualização no chamado " + chamado.getProtocolo(),
                "Há uma nova interação no chamado " + chamado.getProtocolo() + " (" + chamado.getTitulo() + ").");
    }

    public static void updateStatusAndSolucao(int chamadoId, int tecnicoId, StatusChamado status, String solucao) throws SQLException {
        if (findById(chamadoId) == null) {
            throw new IllegalArgumentException("Chamado não encontrado.");
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", status.name());
        data.put("tecnico_id", tecnicoId);
        if (solucao != null && !solucao.isBlank()) {
            data.put("solucao", solucao.trim());
        }
        new DBQuery("chamados").where("id", "=", chamadoId).update(data);
    }
}
