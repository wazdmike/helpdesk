package br.com.helpdesk.models;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import br.com.helpdesk.database.DBQuery;
import br.com.helpdesk.database.RowMapper;
import br.com.helpdesk.database.Rows;
import br.com.helpdesk.dto.RegistroForm;
import br.com.helpdesk.dto.UsuarioDTO;
import br.com.helpdesk.dto.UsuarioForm;
import br.com.helpdesk.enums.Perfil;
import br.com.helpdesk.utils.PasswordSecurity;
import br.com.helpdesk.utils.Sanitize;

public final class Usuario {

    private static final String COLUNAS = "id, nome, email, telefone, perfil, ativo, criado_em";
    private static final Pattern EMAIL_RE = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern TELEFONE_RE = Pattern.compile("^[0-9+()\\-\\s]{8,30}$");
    private static final int SENHA_MIN = 6;
    private static final int SENHA_MAX = 100;

    private static final RowMapper<UsuarioDTO> MAPPER = rs -> {
        UsuarioDTO u = new UsuarioDTO();
        u.setId(rs.getInt("id"));
        u.setNome(rs.getString("nome"));
        u.setEmail(rs.getString("email"));
        u.setTelefone(rs.getString("telefone"));
        u.setPerfil(Perfil.parse(rs.getString("perfil")));
        u.setAtivo(rs.getBoolean("ativo"));
        u.setCriadoEm(Rows.dateTime(rs, "criado_em"));
        return u;
    };

    private record Credencial(UsuarioDTO usuario, String hash) {}

    private Usuario() {}

    public static UsuarioDTO findById(int id) throws SQLException {
        if (id <= 0) return null;
        return new DBQuery("usuarios", COLUNAS).where("id", "=", id).first(MAPPER);
    }

    public static long count() throws SQLException {
        return new DBQuery("usuarios").count();
    }

    public static long countAdminsAtivos() throws SQLException {
        return new DBQuery("usuarios")
                .where("perfil", "=", Perfil.ADMIN.name())
                .where("ativo", "=", 1)
                .count();
    }

    public static boolean emailExists(String email, int excludeId) throws SQLException {
        String cleanEmail = Sanitize.email(email);
        if (cleanEmail.isBlank()) return false;
        DBQuery q = new DBQuery("usuarios").where("email", "=", cleanEmail);
        if (excludeId > 0) {
            q.where("id", "<>", excludeId);
        }
        return q.count() > 0;
    }

    public static List<UsuarioDTO> listAll(String busca, Perfil perfil) throws SQLException {
        DBQuery q = new DBQuery("usuarios", COLUNAS);
        String termo = Sanitize.text(busca);
        if (!termo.isEmpty()) {
            String like = "%" + termo + "%";
            q.whereRaw("nome LIKE ? OR email LIKE ?", like, like);
        }
        if (perfil != null) {
            q.where("perfil", "=", perfil.name());
        }
        return q.orderBy("nome", "ASC").select(MAPPER);
    }

    public static UsuarioDTO authenticate(String email, String senhaDigitada) throws SQLException {
        String cleanEmail = Sanitize.email(email);
        if (cleanEmail.isBlank()) return null;

        Credencial cred = new DBQuery("usuarios", COLUNAS + ", senha")
                .where("email", "=", cleanEmail)
                .first(rs -> new Credencial(MAPPER.map(rs), rs.getString("senha")));
        if (cred == null || !cred.usuario().isAtivo()) return null;

        String hash = cred.hash() != null ? cred.hash() : "";
        boolean valida = PasswordSecurity.verify(senhaDigitada, hash);
        boolean legada = !valida && PasswordSecurity.verifyLegacyUnpeppered(senhaDigitada, hash);
        if (!valida && !legada) {
            return null;
        }
        if (legada || PasswordSecurity.needsRehash(hash)) {
            atualizarSenha(cred.usuario().getId(), senhaDigitada);
        }
        return cred.usuario();
    }

    public static long create(String nome, String email, String telefone, String senha, Perfil perfil) throws SQLException {
        String cleanNome = Sanitize.text(nome);
        String cleanEmail = Sanitize.email(email);
        if (cleanNome.isBlank() || cleanEmail.isBlank() || senha == null || senha.isBlank()) {
            throw new IllegalArgumentException("Nome, e-mail e senha são obrigatórios.");
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("nome", cleanNome);
        data.put("email", cleanEmail);
        data.put("telefone", telefone != null && !telefone.isBlank() ? Sanitize.text(telefone) : null);
        data.put("senha", PasswordSecurity.hash(senha));
        data.put("perfil", (perfil != null ? perfil : Perfil.USUARIO).name());
        data.put("ativo", 1);
        return new DBQuery("usuarios").insert(data);
    }

    public static UsuarioDTO register(RegistroForm form) throws SQLException {
        String nome = Sanitize.text(form.getNome());
        String email = Sanitize.email(form.getEmail());
        String telefone = Sanitize.text(form.getTelefone());
        validarDadosBasicos(nome, email, telefone);
        validarSenha(form.getSenha(), true);

        if (!form.getSenha().equals(form.getConfirmacao())) {
            throw new IllegalArgumentException("A confirmação de senha não confere.");
        }
        if (emailExists(email, 0)) {
            throw new IllegalArgumentException("Este e-mail já está cadastrado.");
        }
        long id = create(nome, email, telefone, form.getSenha(), Perfil.USUARIO);
        return findById((int) id);
    }

    public static void update(UsuarioForm form) throws SQLException {
        UsuarioDTO atual = findById(form.getId());
        if (atual == null) {
            throw new IllegalArgumentException("Usuário não encontrado.");
        }

        String nome = Sanitize.text(form.getNome());
        String email = Sanitize.email(form.getEmail());
        String telefone = Sanitize.text(form.getTelefone());
        validarDadosBasicos(nome, email, telefone);

        if (form.getPerfil() == null) {
            throw new IllegalArgumentException("Perfil inválido.");
        }
        if (emailExists(email, form.getId())) {
            throw new IllegalArgumentException("Este e-mail já está sendo usado por outro usuário.");
        }
        boolean trocarSenha = form.getNovaSenha() != null && !form.getNovaSenha().isEmpty();
        if (trocarSenha) {
            validarSenha(form.getNovaSenha(), false);
        }

        boolean perdeAdmin = atual.getPerfil() == Perfil.ADMIN && atual.isAtivo()
                && (form.getPerfil() != Perfil.ADMIN || !form.isAtivo());
        if (perdeAdmin && countAdminsAtivos() <= 1) {
            throw new IllegalArgumentException("Não é possível rebaixar ou desativar o último administrador ativo.");
        }

        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("nome", nome);
        dados.put("email", email);
        dados.put("telefone", telefone.isEmpty() ? null : telefone);
        dados.put("perfil", form.getPerfil().name());
        dados.put("ativo", form.isAtivo() ? 1 : 0);
        if (trocarSenha) {
            dados.put("senha", PasswordSecurity.hash(form.getNovaSenha()));
        }
        new DBQuery("usuarios").where("id", "=", form.getId()).update(dados);
    }

    public static void delete(int id) throws SQLException {
        UsuarioDTO atual = findById(id);
        if (atual == null) {
            throw new IllegalArgumentException("Usuário não encontrado.");
        }
        if (atual.getPerfil() == Perfil.ADMIN && atual.isAtivo() && countAdminsAtivos() <= 1) {
            throw new IllegalArgumentException("Não é possível excluir o último administrador ativo.");
        }
        if (temVinculos(id)) {
            throw new IllegalArgumentException("Este usuário possui chamados ou interações vinculados e não pode ser excluído. "
                    + "Desative a conta em vez de excluir.");
        }
        new DBQuery("usuarios").where("id", "=", id).delete();
    }

    private static boolean temVinculos(int id) throws SQLException {
        long chamados = new DBQuery("chamados")
                .whereRaw("usuario_id = ? OR tecnico_id = ?", id, id)
                .count();
        if (chamados > 0) return true;
        return new DBQuery("chamado_interacoes").where("autor_id", "=", id).count() > 0;
    }

    private static void atualizarSenha(int id, String senha) throws SQLException {
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("senha", PasswordSecurity.hash(senha));
        new DBQuery("usuarios").where("id", "=", id).update(dados);
    }

    private static void validarDadosBasicos(String nome, String email, String telefone) {
        if (nome.isEmpty()) {
            throw new IllegalArgumentException("Informe o nome.");
        }
        if (nome.length() > 120) {
            throw new IllegalArgumentException("O nome pode ter no máximo 120 caracteres.");
        }
        if (email.isEmpty() || email.length() > 120 || !EMAIL_RE.matcher(email).matches()) {
            throw new IllegalArgumentException("Informe um e-mail válido.");
        }
        if (!telefone.isEmpty() && !TELEFONE_RE.matcher(telefone).matches()) {
            throw new IllegalArgumentException("Telefone inválido. Use apenas números, espaços e + ( ) -.");
        }
    }

    private static void validarSenha(String senha, boolean obrigatoria) {
        if (senha == null || senha.isEmpty()) {
            if (obrigatoria) throw new IllegalArgumentException("Informe uma senha.");
            return;
        }
        if (senha.length() < SENHA_MIN || senha.length() > SENHA_MAX) {
            throw new IllegalArgumentException("A senha deve ter entre " + SENHA_MIN + " e " + SENHA_MAX + " caracteres.");
        }
    }
}
