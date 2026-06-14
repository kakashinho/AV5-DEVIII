# Sistema AutoManager (AutoBots) — AV5 (Microsserviços)

## 🏫 Informações da Disciplina
- **Instituição:** Fatec - Faculdade de Tecnologia
- **Curso:** Desenvolvimento de Software Multiplataforma (DSM) – 3º Semestre
- **Disciplina:** Desenvolvimento WEB III
- **Professor:** Dr. Eng. Gerson Penha
- **Aluno:** Joao Siqueira
- **Atividade:** AV5 — Migração para Microsserviços

---

## 🏗️ Contextualização

Com o sucesso do **AutoManager** nas unidades Toyota e Volkswagen, os CIOs/CEOs dos grupos passaram a exigir acesso às informações das lojas **em tempo real**, para integrar o AutoManager a outros sistemas corporativos.

Para atender a isso, o antigo monólito foi **decomposto em microsserviços RESTful independentes**, cada um responsável por um *bounded context*. Todos os serviços são protegidos por **autenticação e autorização via JWT** e se comunicam entre si (via HTTP) quando precisam compor uma resposta — por exemplo, uma venda que precisa validar o cliente, o veículo e o estoque em serviços diferentes.

O ponto central da entrega são as **5 APIs de relatório por loja** solicitadas pelos diretores (ver seção [Relatórios por Empresa](#-relatórios-por-empresa-as-5-apis-pedidas)).

---

## 🧰 Tecnologias Utilizadas

- **Java 17** + **Spring Boot 3.x**
- **Spring Security + JWT (JJWT)** — autenticação *stateless* em todos os serviços
- **Spring Data JPA / Hibernate** com **H2** (banco em arquivo, persistido em volume Docker)
- **Spring HATEOAS** (Nível 3 de Richardson)
- **Lombok**
- **Docker / Docker Compose** — orquestração dos microsserviços em uma rede interna isolada

---

## 🧩 Arquitetura: os Microsserviços

A entrada é **única**: tudo passa pelo **gateway** na porta `8080`. Os demais serviços rodam na rede interna do Docker e **não expõem portas ao host** — o gateway é a única fronteira pública. Ele valida o token JWT (delegando ao `auth-service`), aplica o controle de acesso de borda e roteia a requisição para o serviço dono do recurso.

```
                    Cliente (Postman / REST Client / outros sistemas)
                                     │  http://localhost:8080
                                     ▼
                          ┌────────────────────┐
                          │   gateway-service   │  (única porta publicada: 8080)
                          │  roteia /auth e /api│
                          └─────────┬──────────┘
            ┌──────────────┬────────┼─────────┬──────────────┬───────────────┐
            ▼              ▼        ▼         ▼              ▼               ▼
      auth-service  usuario-svc  empresa-svc  catalogo-svc  veiculo-svc   venda-svc
        (8085)        (8081)       (8082)       (8083)        (8084)        (8086)
```

| Serviço | Porta interna | Responsabilidade |
|---|---|---|
| **gateway-service** | 8080 (pública) | Porta de entrada única. Valida o JWT, faz o controle de acesso de borda, repropaga o token nas chamadas internas e roteia `/auth/**` e `/api/**` para o serviço correto. Expõe o mapa da API em `GET /`. |
| **auth-service** | 8085 | Autenticação. Emite o JWT no login (senha ou código de barras) e valida tokens (`/auth/validar`). **Não tem banco próprio** — delega a busca de credenciais ao `usuario-service`, garantindo uma única fonte da verdade. |
| **usuario-service** | 8081 | Usuários e seus sub-recursos (documentos, e-mails, telefones, endereços, credenciais), hierarquia de perfis e *ownership*. É a fonte da verdade de identidade. |
| **empresa-service** | 8082 | Empresas (lojas) e a associação de usuários a cada loja. Orquestra os relatórios de clientes/funcionários por empresa, consultando o `usuario-service`. |
| **catalogo-service** | 8083 | Mercadorias (com controle de estoque) e serviços. Fornece o catálogo por loja. |
| **veiculo-service** | 8084 | Veículos e proprietários (placa única, vínculo com o usuário). |
| **venda-service** | 8086 | Vendas (itens de mercadoria e serviço). Valida cliente, funcionário, veículo e estoque chamando os outros serviços; agrega os relatórios de vendas por período e veículos atendidos por loja. |

> **Perfis de acesso (JWT):** `ADMIN` (acesso total), `GERENTE`, `VENDEDOR` e `CLIENTE` (acesso restrito ao próprio cadastro — *ownership*).

---

## ▶️ Como Executar

### Pré-requisitos (dependências)
- **Docker** e **Docker Compose** — é a única dependência obrigatória. O build de cada serviço é feito dentro do contêiner (multi-stage com Maven + Java 17), então **não é preciso ter Java ou Maven instalados na máquina**.
  - [Baixar e instalar o Docker Desktop](https://www.docker.com/products/docker-desktop/)
- **(Opcional)** VS Code com a extensão **REST Client** (`humao.rest-client`) para usar os arquivos de teste `.http` (ver seção de testes).

### Subir todo o ambiente
Na raiz do projeto (onde está o `docker-compose.yml`):

```bash
docker compose up --build
```

Aguarde todos os serviços ficarem de pé — o `gateway-service` depende de todos os outros, então ele é o último a iniciar. Quando tudo estiver pronto, a API estará disponível em:

```
http://localhost:8080
```

Os dados de exemplo (seed) são criados automaticamente no startup. Como cada serviço usa H2 em arquivo com volume Docker, os dados **persistem entre reinícios**. Para zerar tudo:

```bash
docker compose down -v
```

> **Depuração de um serviço isolado:** por padrão só o gateway publica porta. Para acessar um serviço diretamente, descomente o bloco `ports:` dele no `docker-compose.yml`.

---

## 🔑 Como se Autenticar (login)

Todo o acesso é feito **pelo gateway** (`http://localhost:8080`). Primeiro obtenha um token, depois envie-o no header `Authorization: Bearer <token>` nas demais chamadas.

**Login como ADMIN** (acesso total):

```http
POST http://localhost:8080/auth/login
Content-Type: application/json

{ "nomeUsuario": "admin", "senha": "123456" }
```

A resposta traz o `token` JWT. Use-o assim:

```http
GET http://localhost:8080/api/usuarios
Authorization: Bearer <token>
```

### Usuários de seed (senha `123456` para todos)

| Login | Perfil | Observação |
|---|---|---|
| `admin` | ADMIN | acesso total |
| `gerente` | GERENTE | gerencia gerente/vendedor/cliente, catálogo e vendas |
| `vendedor` | VENDEDOR | gerencia clientes, cria vendas próprias |
| `cliente` | CLIENTE | acesso restrito ao próprio cadastro |

**Login por código de barras (crachá, perfil CLIENTE):**

```http
POST http://localhost:8080/auth/login/codigo-barra
Content-Type: application/json

{ "codigo": 12345678 }
```

---

## 📡 Como Acessar as Rotas

Todas as rotas de negócio ficam sob `/api/**` e exigem o header `Authorization: Bearer <token>`. Exemplos (todos via `http://localhost:8080`):

| Recurso | Exemplo |
|---|---|
| Mapa da API | `GET /` |
| Usuários | `GET /api/usuarios` · `GET /api/usuarios/{id}` |
| Empresas | `GET /api/empresas` · `GET /api/empresas/{id}` |
| Catálogo | `GET /api/mercadorias` · `GET /api/servicos` |
| Veículos | `GET /api/veiculos` |
| Vendas | `GET /api/vendas` · `POST /api/vendas` |
| Sub-recursos avulsos | `/api/documentos`, `/api/emails`, `/api/telefones`, `/api/enderecos`, `/api/credenciais` |

As respostas seguem **HATEOAS** (Nível 3 de Richardson): cada recurso traz links de navegação já apontando para o host do gateway (`localhost:8080`), prontos para serem clicados/seguidos.

### 📊 Relatórios por Empresa (as 5 APIs pedidas)

O coração da AV5 — todos restritos a `ADMIN`/`GERENTE`/`VENDEDOR` (CLIENTE recebe `403`):

| # | Relatório | Endpoint |
|---|---|---|
| 1 | Clientes da loja (com documentos, telefones, endereço, perfis) | `GET /api/empresas/{id}/usuarios?perfil=ROLE_CLIENTE` |
| 2 | Funcionários da loja (info completa) | `GET /api/empresas/{id}/usuarios?perfil=ROLE_VENDEDOR` |
| 3 | Mercadorias e serviços da loja | `GET /api/empresas/{id}/mercadorias` · `GET /api/empresas/{id}/servicos` |
| 4 | Itens vendidos pela loja em um período | `GET /api/empresas/{id}/vendas?dataInicio=YYYY-MM-DD&dataFim=YYYY-MM-DD` |
| 5 | Veículos atendidos pela loja | `GET /api/empresas/{id}/veiculos` |

---

## 🧪 Testes (arquivos `.http`)

Os testes foram conduzidos com a extensão **REST Client** do VS Code (`humao.rest-client`), usando arquivos `.http` versionados na pasta [`testes/`](testes/). Cada requisição é separada por `###` e tem um botão **"Send Request"** acima dela — basta clicar para executar e ver a resposta no editor, sem precisar de Postman.

Os arquivos já encadeiam o login com as chamadas seguintes: a requisição de login é nomeada (ex.: `# @name loginAdmin`) e o token é reaproveitado automaticamente nas demais via `Authorization: Bearer {{loginAdmin.response.body.token}}`. Ou seja, é só rodar o login uma vez e depois disparar as outras requisições do arquivo.

Organização da pasta `testes/`:

- [`auth.http`](testes/auth.http) — logins (todos os perfis + código de barras), validação de token e controle de acesso do gateway.
- [`userAdmin/`](testes/userAdmin/) — CRUD completo de cada recurso autenticado como admin: `usuario.http`, `empresa.http`, `mercadoria.http`, `service.http`, `veiculo.http`, `venda.http`, além dos avulsos (`documento.http`, `email.http`, `telefone.http`, `endereco.http`, `credencial.http`).
- [`userAdmin/associacao/`](testes/userAdmin/associacao/) — vínculos de sub-recursos ao usuário (documento, e-mail, telefone, credencial).

> Comece sempre por `auth.http` para gerar o token; depois explore os demais arquivos na ordem que preferir. Os detalhes de seed e a ordem sugerida estão em [`testes/README.md`](testes/README.md).