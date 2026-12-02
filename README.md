# Helpdesk

Sistema de chamados de suporte em **Java 17**, **Servlet 4.0**, **JSP** e **JDBC** (Apache Tomcat 9 + MySQL), orientado por configuração JSON.

---

### Recursos Principais
* **Roteamento Declarativo (`RouterServlet` + `WEB-INF/etc/routes.json`):** Um único `@WebServlet("/")` mapeia rotas, métodos HTTP, controllers, actions e controle de acesso (`auth` e `roles`), tratando `401`, `403`, `404` e `405` automaticamente.
* **Configuração Centralizada (`Config` + `WEB-INF/etc/config.json`):** Banco de dados, credenciais, pepper de senha e simulação de notificações configuráveis sem recompilar.
* **Auto-Provisionamento (`DatabaseProvisioner`):** Cria o banco `helpdesk_db`, executa o `script.sql` e popula os usuários de teste automaticamente no primeiro acesso.
* **Diagnóstico de Banco (`DbErrorDiagnosis` + `erro-db.jsp`):** Exibe a causa exata e passos de correção caso o banco esteja offline, sem tabelas ou com credenciais incorretas.
* **Query Builder (`DBQuery`):** Consultas fluentes com `PreparedStatement` e bloqueio de `UPDATE`/`DELETE` sem `WHERE`.
* **Segurança:** Senhas com **HMAC-SHA256 (Pepper) + BCrypt (custo 12)**, escape XSS (`Sanitize.html`) e views protegidas em `WEB-INF/views/`.

---

### Perfis de Acesso

| Perfil | Permissões |
| :--- | :--- |
| **Usuário** | Criar conta, abrir chamados, acompanhar e responder **apenas os próprios** chamados. |
| **Técnico** | Visualizar **todos** os chamados, responder, alterar status e registrar solução. |
| **Administrador** | Tudo do técnico + gerenciar usuários (listar, buscar, editar, ativar/desativar e excluir). |

---

### Usuários de Teste (Seed Automático)

Criados automaticamente quando a tabela `usuarios` está vazia:

| Perfil | Nome | E-mail | Senha |
| :--- | :--- | :--- | :--- |
| **Administrador** | Admin Teste | `admin@teste.local` | `123456` |
| **Técnico** | Tecnico Teste | `tecnico@teste.local` | `123456` |
| **Usuário** | Usuario Teste | `usuario@teste.local` | `123456` |

---

### Como Executar (Eclipse + Tomcat 9)

1. Inicie o **MySQL/MariaDB** na porta `3306` (padrão `root` sem senha, ajustável em `WEB-INF/etc/config.json`).
2. Importe o projeto no Eclipse (*Dynamic Web Project*, **Java 17**, **Apache Tomcat v9.0**) e clique em **Run As > Run on Server**.
3. Acesse **`http://localhost:8080/helpdesk/`**.

---

### Documentação Técnica

Diagramas de arquitetura, ER, referência completa das 40 classes e roteiro de testes estão disponíveis em **[MANUAL.md](MANUAL.md)**.