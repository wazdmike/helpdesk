# Helpdesk J2EE — Manual Técnico

**Stack:** Java 17 · Servlet 4.0 · JSP · JDBC · Apache Tomcat 9 · MySQL

---

## Sumário

1. [Arquitetura e Estrutura de Pastas](#1-arquitetura-e-estrutura-de-pastas)
2. [Arquivos de Configuração (`WEB-INF/etc/`)](#2-arquivos-de-configuração-web-infetc)
3. [Ciclo de Vida da Requisição](#3-ciclo-de-vida-da-requisição)
4. [Segurança e Controle de Acesso](#4-segurança-e-controle-de-acesso)
5. [Banco de Dados, Usuários de Teste e Diagnóstico](#5-banco-de-dados-usuários-de-teste-e-diagnóstico)
6. [Referência das Classes (Pacote por Pacote)](#6-referência-das-classes-pacote-por-pacote)
7. [Views JSP (`WEB-INF/views`)](#7-views-jsp-web-infviews)
8. [Execução e Roteiro de Testes](#8-execução-e-roteiro-de-testes)

---

## 1. Arquitetura e Estrutura de Pastas

### Fluxo Geral

![Fluxo Geral](docs/fluxo-geral.svg)

### Estrutura de Diretórios

```text
helpdesk/
├── src/main/java/br/com/helpdesk/
│   ├── routes/        # RouterServlet (roteador único)
│   ├── controllers/   # BaseController, AuthController, ChamadoController, UsuarioController
│   ├── models/        # Usuario, Categoria, Chamado, ChamadoInteracao
│   ├── database/      # DBConnection, DatabaseProvisioner, DbErrorDiagnosis, DBQuery, RowMapper, Rows
│   ├── dto/           # UsuarioDTO, UsuarioForm, RegistroForm, ChamadoDTO, ChamadoResumoDTO, ChamadoForm, InteracaoDTO, CategoriaDTO, EstatisticasDTO
│   ├── enums/         # Rotulavel, Perfil, StatusChamado, Prioridade
│   ├── mail/          # Mail, Sms, Outbox
│   └── utils/         # Config, Url, Sanitize, RequestHelper, JsonResponse, Formato, CodeGenerator, PasswordSecurity, BCrypt
└── src/main/webapp/
    ├── assets/        # css/app.css, js/app.js
    └── WEB-INF/       # Protegido contra acesso direto via URL
        ├── etc/       # config.json, routes.json, script.sql
        ├── lib/       # JARs (Gson, drivers JDBC, Jakarta Mail)
        ├── views/     # Páginas JSP, fragmentos (.jspf) e erros/
        └── web.xml    # Descritor Servlet 4.0
```

> As JSPs ficam dentro de `WEB-INF/views/`, impedindo acesso direto pelo navegador. Toda tela passa obrigatoriamente pelo `RouterServlet`.

### Relacionamento entre Classes Principais

![Relacionamento entre Classes Principais](docs/relacionamento-classes.svg)

---

## 2. Arquivos de Configuração (`WEB-INF/etc/`)

### 2.1 `config.json`

Centraliza ambiente, conexão JDBC, segurança de senha e simulação de notificações.

```json
{
    "app": { "debug": true },
    "paths": {
        "routes": "WEB-INF/etc/routes.json",
        "storage": "WEB-INF/storage",
        "sql_script": "WEB-INF/etc/script.sql"
    },
    "database": {
        "default": "mysql",
        "auto_provision": true,
        "connections": {
            "mysql":     { "driver": "mysql",     "host": "127.0.0.1", "port": 3306, "dbname": "helpdesk_db",        "user": "root", "password": "" },
            "pgsql":     { "driver": "pgsql",     "host": "127.0.0.1", "port": 5432, "dbname": "helpdesk_db",        "user": "postgres", "password": "" },
            "sqlite":    { "driver": "sqlite",    "host": "127.0.0.1", "port": 0,    "dbname": "helpdesk_db.sqlite", "user": "", "password": "" },
            "sqlserver": { "driver": "sqlserver", "host": "127.0.0.1", "port": 1433, "dbname": "helpdesk_db",        "user": "sa", "password": "" }
        }
    },
    "security": {
        "password_pepper": "HelpdeskPepper_2026_ChangeInProd_987654321",
        "bcrypt_cost": 12
    },
    "mail": { "enabled": true, "simulate_in_dev": true },
    "sms":  { "enabled": true, "simulate_in_dev": true }
}
```

**Chaves ativas no código:**

| Chave | Classe | Função |
| :--- | :--- | :--- |
| `app.debug` | `RouterServlet` | `true` recarrega `routes.json` a cada requisição. |
| `paths.routes` / `sql_script` / `storage` | `RouterServlet`, `DatabaseProvisioner`, `Outbox` | Caminhos dos arquivos de configuração e logs. |
| `database.default` | `DBConnection`, `DatabaseProvisioner`, `DbErrorDiagnosis` | Perfil de banco ativo (`mysql`, `pgsql`, etc.). |
| `database.auto_provision` | `DatabaseProvisioner` | `true` cria banco e tabelas automaticamente. |
| `database.connections.<perfil>.*` | `DBConnection` | `driver`, `host`, `port`, `dbname`, `user`, `password`. |
| `security.password_pepper` / `bcrypt_cost` | `PasswordSecurity` | Chave secreta HMAC-SHA256 e custo do BCrypt. |
| `mail.*` / `sms.*` | `Outbox` | Ativa envio e define modo simulação em log/console. |

### 2.2 `routes.json`

Define todas as rotas, verbos HTTP, controllers, métodos e regras de acesso.

```json
{
    "method": "POST",
    "path": "/chamados/status",
    "controller": "br.com.helpdesk.controllers.ChamadoController",
    "action": "updateStatus",
    "auth": true,
    "roles": ["TECNICO", "ADMIN"]
}
```

* `method`: `GET` ou `POST` (outro verbo na mesma URL retorna **405**).
* `path`: URL exata sem `contextPath`.
* `controller` / `action`: classe completa e método público sem parâmetros.
* `auth`: `true` exige sessão ativa (sem login retorna **401**).
* `roles`: perfis permitidos (`USUARIO`, `TECNICO`, `ADMIN`). Fora da lista retorna **403**. `ADMIN` não tem bypass automático — precisa constar na lista.

**Tabela de Rotas (17 rotas):**

| Método | Rota | Controller → Action | Acesso |
| :--- | :--- | :--- | :--- |
| GET | `/` e `/login` | `AuthController.loginForm` | Público |
| POST | `/login` | `AuthController.login` | Público |
| GET | `/logout` | `AuthController.logout` | Público |
| GET | `/registro` | `AuthController.registroForm` | Público |
| POST | `/registro` | `AuthController.registro` | Público |
| GET | `/dashboard` | `ChamadoController.dashboard` | USUARIO, TECNICO, ADMIN |
| GET | `/chamados` | `ChamadoController.index` | USUARIO, TECNICO, ADMIN |
| GET | `/chamados/novo` | `ChamadoController.createForm` | USUARIO, TECNICO, ADMIN |
| POST | `/chamados/novo` | `ChamadoController.store` | USUARIO, TECNICO, ADMIN |
| GET | `/chamados/ver` | `ChamadoController.show` | USUARIO, TECNICO, ADMIN (dono ou equipe) |
| POST | `/chamados/responder` | `ChamadoController.responder` | USUARIO, TECNICO, ADMIN (dono ou equipe) |
| POST | `/chamados/status` | `ChamadoController.updateStatus` | **TECNICO, ADMIN** |
| GET | `/usuarios` | `UsuarioController.index` | **ADMIN** |
| GET | `/usuarios/editar` | `UsuarioController.editForm` | **ADMIN** |
| POST | `/usuarios/editar` | `UsuarioController.update` | **ADMIN** |
| POST | `/usuarios/excluir` | `UsuarioController.delete` | **ADMIN** |

### 2.3 `script.sql`

Cria as 4 tabelas (`CREATE TABLE IF NOT EXISTS`) e insere as categorias iniciais (`ON DUPLICATE KEY UPDATE`):
* **Hardware** (SLA: 24h)
* **Software** (SLA: 24h)
* **Rede e Internet** (SLA: 8h)
* **Acesso e Permissões** (SLA: 12h)

---

## 3. Ciclo de Vida da Requisição

![Ciclo de Vida da Requisição](docs/ciclo-vida.svg)

**Etapas no `RouterServlet.service()`:**
1. Configura UTF-8 e vincula o `ServletContext` ao `Config`.
2. Recarrega `routes.json` se `app.debug == true`.
3. Executa `DatabaseProvisioner.checkAndProvision()`. Em caso de falha, renderiza `erro-db.jsp` (**HTTP 503**).
4. Extrai o caminho relativo sem `contextPath` e remove barra final.
5. Busca a rota: retorna **405** se o método diferir, ou **404** se não existir.
6. Valida sessão (**401**; ou JSON em requisições AJAX) e `roles` (**403**).
7. Instancia o controller via reflexão, injeta `req`/`resp` (`initContext`) e executa `action`.
8. Captura `SQLException` em tempo de execução e redireciona para `erro-db.jsp`.

**Helpers de resposta no `BaseController`:**
* `render("/view.jsp")` — forward interno para `WEB-INF/views/view.jsp`.
* `redirect("/rota")` — `sendRedirect` já com `contextPath`.
* `flash("success" | "danger" | "warning", "msg")` — mensagem exibida uma única vez no próximo carregamento via `_header.jspf`.

---

## 4. Segurança e Controle de Acesso

### Sessão e Visibilidade de Dados
* Sessão expira em **60 minutos** (`web.xml`) e armazena `UsuarioDTO` na chave `"usuario"` (sem hash de senha).
* **Chamados**: `USUARIO` visualiza e interage apenas com seus próprios chamados (`Chamado.listVisible` / `Chamado.canAccess`). `TECNICO` e `ADMIN` (`Perfil.isEquipe()`) acessam todos.
* **Contas (`UsuarioController`)**:
  * Admin não pode alterar o próprio perfil, desativar ou excluir a si mesmo.
  * Sistema bloqueia rebaixamento, desativação ou exclusão do último admin ativo.
  * Usuários vinculados a chamados ou interações não podem ser excluídos (apenas desativados).
  * Auto-cadastro (`/registro`) cria sempre perfil `USUARIO`.

### Criptografia de Senhas

![Criptografia de Senhas](docs/criptografia-senhas.svg)

* O *Pepper* reside apenas no `config.json`. Alterá-lo invalida hashes existentes.
* No login, hashes antigos (sem pepper ou com custo diferente) são atualizados automaticamente (*rehash*).

### XSS e SQL Injection
* **XSS**: todas as saídas dinâmicas nas JSPs devem usar `Sanitize.html(...)`.
* **SQL Injection**: todos os valores são vinculados via `PreparedStatement`. `DBQuery` bloqueia `UPDATE` e `DELETE` sem cláusula `WHERE`. Nunca passe entrada do usuário como nome de tabela ou coluna.

---

## 5. Banco de Dados, Usuários de Teste e Diagnóstico

### 5.1 Modelo Entidade-Relacionamento

![Modelo ER](docs/modelo-er.svg)

* `usuarios.perfil`: `USUARIO`, `TECNICO`, `ADMIN`
* `chamados.prioridade`: `BAIXA`, `MEDIA`, `ALTA`, `URGENTE`
* `chamados.status`: `ABERTO`, `EM_ANDAMENTO`, `AGUARDANDO_USUARIO`, `RESOLVIDO`, `FECHADO`
* `chamados.protocolo`: formato `HD-AAAAMMDD-XXXXX`

### 5.2 Fluxo de Status do Chamado

![Fluxo de Status do Chamados](docs/fluxo-status-chamado.svg)

A primeira resposta de um membro da equipe atribui automaticamente o `tecnico_id` ao chamado.

### 5.3 Auto-Provisionamento e Usuários de Teste (Seed)

Na primeira requisição, `DatabaseProvisioner.checkAndProvision()`:
1. Executa `CREATE DATABASE IF NOT EXISTS helpdesk_db`.
2. Verifica a existência das 4 tabelas e executa `script.sql` se necessário.
3. Popula os usuários padrão caso `usuarios` esteja vazia.

| Perfil | Nome | E-mail | Senha | Telefone |
| :--- | :--- | :--- | :--- | :--- |
| **Administrador** | Admin Teste | `admin@teste.local` | `123456` | 11999990001 |
| **Técnico** | Tecnico Teste | `tecnico@teste.local` | `123456` | 11999990002 |
| **Usuário** | Usuario Teste | `usuario@teste.local` | `123456` | 11999990003 |

* Para recriar do zero: `DROP DATABASE helpdesk_db;` no MySQL e recarregue qualquer rota.
* Se a tabela `usuarios` estiver vazia no momento do login, o `AuthController` cria o primeiro usuário que tentar logar como `ADMIN`.

### 5.4 Diagnóstico de Falhas de Banco (`erro-db.jsp`)

![Diagnóstico de Falhas de Banco](docs/diagnostico-falha-banco.svg)

**Erros classificados por `DbErrorDiagnosis.Kind`:**
* `SERVICE_DOWN` — serviço parado, host/porta incorretos ou firewall.
* `BAD_CREDENTIALS` — usuário ou senha inválidos.
* `UNKNOWN_DATABASE` — banco não existe e sem permissão de criação.
* `MISSING_TABLES` — tabelas ausentes.
* `DRIVER_MISSING` — JAR do driver ausente em `WEB-INF/lib`.
* `UNKNOWN` — demais exceções JDBC.

---

## 6. Referência das Classes (Pacote por Pacote)

| Pacote | Classes (40 no total) |
| :--- | :--- |
| `routes` (1) | `RouterServlet` |
| `controllers` (4) | `BaseController`, `AuthController`, `ChamadoController`, `UsuarioController` |
| `models` (4) | `Usuario`, `Categoria`, `Chamado`, `ChamadoInteracao` |
| `database` (6) | `DBConnection`, `DatabaseProvisioner`, `DbErrorDiagnosis`, `DBQuery`, `RowMapper`, `Rows` |
| `dto` (9) | `UsuarioDTO`, `UsuarioForm`, `RegistroForm`, `ChamadoDTO`, `ChamadoResumoDTO`, `ChamadoForm`, `InteracaoDTO`, `CategoriaDTO`, `EstatisticasDTO` |
| `enums` (4) | `Rotulavel`, `Perfil`, `StatusChamado`, `Prioridade` |
| `mail` (3) | `Mail`, `Sms`, `Outbox` |
| `utils` (9) | `Config`, `Url`, `Sanitize`, `RequestHelper`, `JsonResponse`, `Formato`, `CodeGenerator`, `PasswordSecurity`, `BCrypt` |

### `routes`
* **`RouterServlet`**: `@WebServlet("/")`. Gerencia `init()`, `service()`, `isAuthorized()`, `renderErrorPage()`, `renderDatabaseError()` e `destroy()`. Não aborta o `init()` se o banco estiver offline para permitir exibição da tela de diagnóstico nas requisições.

### `controllers`
* **`BaseController`**: Superclasse abstrata instanciada por requisição. Fornece `initContext()`, `render()`, `redirect()`, `currentUser()`, `startSession()` e `flash()`.
* **`AuthController`**: `loginForm`, `login`, `logout`, `registroForm`, `registro`.
* **`ChamadoController`**: `dashboard`, `index`, `createForm`, `store`, `show`, `responder`, `updateStatus`.
* **`UsuarioController`**: `index`, `editForm`, `update`, `delete`.

### `models` (métodos estáticos + `DBQuery`)
* **`Usuario`**: `findById`, `count`, `countAdminsAtivos`, `emailExists`, `listAll`, `authenticate`, `create`, `register`, `update`, `delete`.
* **`Categoria`**: `all()`.
* **`Chamado`**: `listVisible`, `summaryStats`, `findById`, `canAccess`, `create`, `addResposta`, `updateStatusAndSolucao`.
* **`ChamadoInteracao`**: `listByChamado`, `add`.

### `database`
* **`DBConnection`**: Gerencia conexões estáticas revalidadas (`getStaticConnection()`, `createConnection()`, `createServerConnection()`, `closeAll()`).
* **`DatabaseProvisioner`**: `checkAndProvision()` (sincronizado, com travas `checkedOk` e `running`).
* **`DbErrorDiagnosis`**: `from(Throwable)` e `fromMessage(String)`. Nunca expõe a senha do banco.
* **`DBQuery`**: Query builder fluente (`where`, `whereRaw`, `join`, `orderBy`, `select`, `first`, `count`, `insert`, `update`, `delete`).
  ```java
  UsuarioDTO u = new DBQuery("usuarios", "id, nome, email, perfil, ativo")
          .where("email", "=", "admin@teste.local")
          .first(MAPPER);

  long id = new DBQuery("chamado_interacoes").insert(dadosMap);

  int rows = new DBQuery("chamados").where("id", "=", 10).update(mudancaMap);
  ```
* **`RowMapper<T>`**: Interface funcional `T map(ResultSet rs)`.
* **`Rows`**: Helpers `dateTime(rs, col)` e `integer(rs, col)` para valores `NULL`.

### `dto`
* **`UsuarioDTO`** (`Serializable`, mantido na sessão; `getIniciais()`, `getPrimeiroNome()`), **`UsuarioForm`**, **`RegistroForm`**, **`ChamadoForm`**, **`ChamadoDTO`**, **`ChamadoResumoDTO`**, **`InteracaoDTO`**, **`CategoriaDTO`**, **`EstatisticasDTO`**.

### `enums`
* **`Rotulavel`**: Interface com `getRotulo()`, `getCor()`, `getBadgeClass()` e `Rotulavel.parse(Class, String)` (retorna `null` em vez de lançar exceção).
* **`Perfil`**: `USUARIO`, `TECNICO`, `ADMIN` (`isEquipe()`).
* **`StatusChamado`**: `ABERTO`, `EM_ANDAMENTO`, `AGUARDANDO_USUARIO`, `RESOLVIDO`, `FECHADO` (`isEmAtendimento()`, `isEncerrado()`).
* **`Prioridade`**: `BAIXA`, `MEDIA`, `ALTA`, `URGENTE`.

### `mail`
* **`Mail.send(to, subject, body)`** e **`Sms.send(phone, message)`**: Delegam para **`Outbox.deliver()`**, que imprime no console (`[SIMULACAO EMAIL]` / `[SIMULACAO SMS]`) e grava em `WEB-INF/storage/<canal>-sim.log`.

### `utils`
* **`Config`**: `bindServletContext`, `reload`, `getString`, `getInt`, `getBoolean`, `readResourceText`.
* **`Url`**: `to(req, path)`, `asset(req, path)`, `currentPath(req)`.
* **`Sanitize`**: `text`, `email`, `html` (escape XSS), `toInt`.
* **`RequestHelper`**: `getString`, `getInt`.
* **`JsonResponse`**: `send`, `error`.
* **`Formato`**: `dataHora`, `iniciais`, `primeiroNome`.
* **`CodeGenerator`**: `protocoloChamado()` (`HD-AAAAMMDD-XXXXX` sem caracteres ambíguos).
* **`PasswordSecurity`**: `hash`, `verify`, `verifyLegacyUnpeppered`, `needsRehash`, `hmacSha256`.
* **`BCrypt`**: Implementação Java pura compatível com `$2a$`, `$2b$` e `$2y$`.

---

## 7. Views JSP (`WEB-INF/views`)

* **Fragmentos (`.jspf`)**: `_head.jspf`, `_header.jspf` (navbar + flash + `navUser`), `_footer.jspf`, `_scripts.jspf`, `_tabela-chamados.jspf`, `_erro.jspf`.
* **Telas**: `login.jsp`, `registro.jsp`, `dashboard.jsp`, `chamados.jsp`, `chamado-novo.jsp`, `chamado-detalhe.jsp`, `usuarios.jsp`, `usuario-editar.jsp`, `erro.jsp`, `erros/401.jsp`, `erros/403.jsp`, `erros/404.jsp`, `erros/500.jsp`, `erros/erro-db.jsp`.

**Template padrão de página autenticada:**
```jsp
<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<% String pageTitle = "Título"; %>
<%@ include file="/WEB-INF/views/_header.jspf" %>

  <p><%= Sanitize.html(valor) %></p>

<%@ include file="/WEB-INF/views/_footer.jspf" %>
```

---

## 8. Execução e Roteiro de Testes

### Eclipse + Tomcat 9
1. Importe o projeto (`File > Import > Existing Projects into Workspace`), configurado para **Java 17** e **Apache Tomcat v9.0**.
2. Inicie o MySQL e ajuste `user`/`password` em `WEB-INF/etc/config.json` se necessário.
3. Execute **Run As > Run on Server** e acesse `http://localhost:8080/helpdesk/`.
