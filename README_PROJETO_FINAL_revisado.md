# MovieFlix Analytics

Projeto final integrado de desenvolvimento de software, DevOps e engenharia de dados.

O MovieFlix Analytics é uma aplicação para cadastro de filmes, usuários e avaliações. Ela é executada com Docker Compose, integrada a um pipeline de CI/CD e a uma arquitetura analítica com Data Lake, Data Warehouse e Data Mart.

> **Situação:** este documento é a especificação completa para implementar o projeto do zero, em etapas. O backend é em **Quarkus**. Qualquer exemplo em Spring Boot de documentos anteriores deve ser ignorado.
>
> Todos os dados de usuários e avaliações usados no projeto devem ser **fictícios**.

---

## 0. Como usar este documento com uma IA

1. Envie este arquivo inteiro para a IA no início da conversa.
2. Peça **uma etapa por vez**, usando o prompt sugerido no fim de cada etapa (seção 7).
3. Antes de passar para a próxima etapa, rode os comandos de **validação** e confira os **critérios de aceite**.
4. Faça commit e Pull Request ao final de cada etapa (ou grupo pequeno de etapas).

### Regras gerais para a IA (valem para todas as etapas)

- Implemente **somente** a etapa solicitada. Não altere arquivos de outras etapas, a menos que a etapa diga explicitamente.
- Use **exatamente** os nomes de pacotes, classes, arquivos, tabelas, colunas, endpoints e campos JSON definidos neste documento.
- Backend em **Quarkus 3 + Java 21**. Não use Spring.
- Não inclua nada da seção **Fora do escopo** (seção 11).
- Entregue **arquivos completos** (não trechos), sempre com o caminho relativo à raiz do repositório.
- Ao final de cada etapa, liste os arquivos criados/alterados e os comandos para validar.
- Nunca coloque senhas ou tokens reais em arquivos versionados.
- Se algo não estiver especificado, escolha a opção mais simples e **informe a decisão** na resposta.

---

## 1. Objetivos

- Disponibilizar uma API REST com cadastro de filmes, usuários e avaliações.
- Executar PostgreSQL, Quarkus e Nginx em contêineres.
- Automatizar testes (CI) e publicação de imagens (CD) com GitHub Actions.
- Publicar imagens versionadas no Docker Hub.
- Demonstrar um fluxo completo de dados:

```
API REST -> PostgreSQL (schema app) -> CSV (Data Lake) -> ETL Python -> PostgreSQL (schema dw) -> Views (schema mart)
```

---

## 2. Arquitetura

```
Usuário
  |
  v
Nginx :80  (único serviço exposto para a aplicação)
  |
  v
Quarkus :8080  (rede interna do Compose, serviço "backend")
  |
  v
PostgreSQL :5432  (serviço "postgres", porta publicada para o ETL rodar no host)
  +-- schema app  (dados operacionais, tabelas criadas pelo Hibernate)
  +-- schema dw   (modelo estrela, tabelas criadas por script SQL)
  +-- schema mart (views analíticas, criadas por script SQL)
```

- O **CI/CD** automatiza o código: testes, build da imagem, smoke test e publicação.
- O **ETL** trata os dados de forma independente e é executado manualmente.
- O Data Mart **não** é atualizado a cada avaliação. Ele só reflete dados novos após uma nova execução do ETL.

---

## 3. Tecnologias

| Área | Tecnologia |
|---|---|
| Backend | Java 21 e Quarkus 3 |
| API REST | Quarkus REST com Jackson (Jakarta REST) |
| Persistência | Hibernate ORM com Panache (padrão Repository) |
| Validação | Hibernate Validator (Jakarta Bean Validation) |
| Monitoramento | SmallRye Health |
| Banco operacional e analítico | PostgreSQL 16 |
| Testes | JUnit 5, `@QuarkusTest`, REST Assured, Mockito (`quarkus-junit5-mockito`) e H2 em memória |
| Build | Maven |
| Containers | Docker e Docker Compose |
| Proxy reverso | Nginx |
| CI/CD | GitHub Actions |
| Registro de imagens | Docker Hub |
| Data Lake e ETL | Python 3.12, pandas, SQLAlchemy, psycopg2-binary e requests |
| Data Warehouse e Data Mart | SQL PostgreSQL |

---

## 4. Estrutura final do repositório

```
movieflix-analytics/
├── backend/
│   ├── src/main/java/com/movieflix/
│   │   ├── entity/        Filme.java, Usuario.java, Avaliacao.java
│   │   ├── repository/    FilmeRepository.java, UsuarioRepository.java, AvaliacaoRepository.java
│   │   ├── dto/           FilmeRequest.java, FilmeResponse.java, UsuarioRequest.java,
│   │   │                  UsuarioResponse.java, AvaliacaoRequest.java, AvaliacaoResponse.java,
│   │   │                  ErroResponse.java
│   │   ├── service/       FilmeService.java, UsuarioService.java, AvaliacaoService.java
│   │   ├── resource/      FilmeResource.java, UsuarioResource.java, AvaliacaoResource.java
│   │   └── exception/     RecursoNaoEncontradoException.java, RecursoNaoEncontradoMapper.java
│   ├── src/main/resources/application.properties
│   ├── src/test/java/com/movieflix/
│   │   ├── FilmeResourceTest.java
│   │   ├── AvaliacaoResourceTest.java
│   │   ├── AvaliacaoServiceTest.java
│   │   └── HealthCheckTest.java
│   ├── pom.xml
│   ├── Dockerfile
│   └── .dockerignore
├── data/
│   ├── lake/              movies.csv (versionado), users.csv e ratings.csv (gerados)
│   ├── etl/               requirements.txt, seed_api.py, extrair_app.py, carregar_dw.py
│   ├── warehouse/         01_schemas.sql, 02_dw_tabelas.sql
│   └── mart/              03_mart_views.sql
├── nginx/
│   └── nginx.conf
├── .github/workflows/
│   ├── ci.yml
│   └── cd.yml
├── docker-compose.yml
├── .env.example
├── .gitignore
└── README.md
```

---

## 5. Especificação funcional

### 5.1 Modelo de dados operacional (schema `app`)

As tabelas são criadas pelo Hibernate. Os nomes de tabela e coluna devem ser fixados com `@Table(schema = "app", name = ...)` e `@Column(name = ...)`, porque o ETL depende deles.

**`app.filme`**

| Coluna | Tipo | Regra |
|---|---|---|
| `id` | BIGINT, identity | PK, `@GeneratedValue(strategy = IDENTITY)` |
| `titulo` | VARCHAR(200) | obrigatório |
| `genero` | VARCHAR(50) | obrigatório |
| `ano` | INT | obrigatório, entre 1888 e 2100 |

**`app.usuario`**

| Coluna | Tipo | Regra |
|---|---|---|
| `id` | BIGINT, identity | PK |
| `nome` | VARCHAR(100) | obrigatório |
| `email` | VARCHAR(150) | obrigatório, formato de e-mail válido |
| `pais` | VARCHAR(60) | obrigatório |
| `idade` | INT | obrigatório, entre 1 e 120 |

**`app.avaliacao`**

| Coluna | Tipo | Regra |
|---|---|---|
| `id` | BIGINT, identity | PK |
| `usuario_id` | BIGINT | FK para `app.usuario` (`@ManyToOne`, obrigatório) |
| `filme_id` | BIGINT | FK para `app.filme` (`@ManyToOne`, obrigatório) |
| `nota` | INT | obrigatório, entre 1 e 5 |
| `data_avaliacao` | TIMESTAMP | preenchido pelo service com a data/hora atual |

Um mesmo usuário **pode** avaliar o mesmo filme mais de uma vez. O ETL trata esses duplicados (seção 7, Etapa 14).

### 5.2 Contratos JSON

**Requests**

```json
// POST /filmes  (FilmeRequest)
{ "titulo": "Matrix", "genero": "Ficcao", "ano": 1999 }

// POST /usuarios  (UsuarioRequest)
{ "nome": "Ana Silva", "email": "ana@exemplo.com", "pais": "Brasil", "idade": 28 }

// POST /avaliacoes  (AvaliacaoRequest)
{ "usuarioId": 1, "filmeId": 1, "nota": 5 }
```

**Responses**

```json
// FilmeResponse
{ "id": 1, "titulo": "Matrix", "genero": "Ficcao", "ano": 1999 }

// UsuarioResponse
{ "id": 1, "nome": "Ana Silva", "email": "ana@exemplo.com", "pais": "Brasil", "idade": 28 }

// AvaliacaoResponse
{ "id": 1, "usuarioId": 1, "filmeId": 1, "nota": 5, "dataAvaliacao": "2026-12-22T15:30:00" }

// ErroResponse (usado no 404)
{ "status": 404, "mensagem": "Filme 99 não encontrado" }
```

DTOs devem ser `record`. As anotações de validação ficam nos records de request:

| DTO | Validações |
|---|---|
| `FilmeRequest` | `titulo`: `@NotBlank @Size(max=200)` · `genero`: `@NotBlank @Size(max=50)` · `ano`: `@NotNull @Min(1888) @Max(2100)` |
| `UsuarioRequest` | `nome`: `@NotBlank @Size(max=100)` · `email`: `@NotBlank @Email @Size(max=150)` · `pais`: `@NotBlank @Size(max=60)` · `idade`: `@NotNull @Min(1) @Max(120)` |
| `AvaliacaoRequest` | `usuarioId`: `@NotNull` · `filmeId`: `@NotNull` · `nota`: `@NotNull @Min(1) @Max(5)` |

### 5.3 Endpoints

| Método | Endpoint | Descrição | Respostas |
|---|---|---|---|
| POST | `/filmes` | Cadastrar filme | 201 (corpo `FilmeResponse`) ou 400 |
| GET | `/filmes` | Listar filmes (ordenados por `id`) | 200 |
| GET | `/filmes/{id}` | Buscar filme | 200 ou 404 |
| GET | `/filmes/{id}/avaliacoes` | Listar avaliações de um filme | 200 ou 404 (filme inexistente) |
| POST | `/usuarios` | Cadastrar usuário | 201 ou 400 |
| GET | `/usuarios` | Listar usuários (ordenados por `id`) | 200 |
| POST | `/avaliacoes` | Cadastrar avaliação | 201, 400 ou 404 |
| GET | `/avaliacoes` | Listar avaliações (ordenadas por `id`) | 200 |
| GET | `/q/health/ready` | Verificar se a aplicação está pronta | 200 com `"status": "UP"` |

### 5.4 Regras de negócio e tratamento de erros

- A nota deve estar entre 1 e 5. Fora disso, o retorno é **400**.
- Campos inválidos em qualquer POST retornam **400**. Use o tratamento padrão do Quarkus para `@Valid`, sem mapper customizado.
- `usuarioId` ou `filmeId` inexistente em `POST /avaliacoes` retorna **404** com `ErroResponse`.
- `GET /filmes/{id}` e `GET /filmes/{id}/avaliacoes` com filme inexistente retornam **404** com `ErroResponse`.
- O 404 é gerado lançando `RecursoNaoEncontradoException` no service e convertido por `RecursoNaoEncontradoMapper` (`ExceptionMapper`).
- O POST retorna **201** com o recurso criado no corpo e o header `Location` (ex.: `/filmes/1`).
- Operações de escrita usam `@Transactional` no service.
- O readiness (`/q/health/ready`) inclui automaticamente o check do datasource fornecido pelo SmallRye Health.

---

## 6. Variáveis de ambiente

Arquivo `.env.example` (versionado). O `.env` real **não** é versionado:

```env
# Banco
POSTGRES_DB=movieflix
POSTGRES_USER=movieflix
POSTGRES_PASSWORD=movieflix

# Docker Hub (apenas o usuário, nunca o token)
DOCKERHUB_USERNAME=seu_usuario

# Scripts Python (executados no host)
DW_URL=postgresql+psycopg2://movieflix:movieflix@localhost:5432/movieflix
API_URL=http://localhost
```

Secrets no GitHub (*Settings → Secrets and variables → Actions*):

| Secret | Uso |
|---|---|
| `DOCKERHUB_USERNAME` | usuário do Docker Hub (minúsculo) |
| `DOCKERHUB_TOKEN` | Access Token criado no Docker Hub (*Account settings → Personal access tokens*) |

---

## 7. Etapas de implementação

Visão geral e dependências:

| Etapa | Nome | Responsável | Depende de |
|---|---|---|---|
| 0 | Repositório e esqueleto | Integrante 2 | — |
| 1 | Projeto Quarkus e configuração | Integrante 1 | 0 |
| 2 | Entidades e repositórios | Integrante 1 | 1 |
| 3 | DTOs, services e exceções | Integrante 1 | 2 |
| 4 | Resources REST | Integrante 1 | 3 |
| 5 | Testes automatizados | Integrante 1 | 4 |
| 6 | Dockerfile do backend | Integrante 2 | 1 |
| 7 | Scripts SQL de inicialização (schemas e DW) | Integrante 3 | 0 |
| 8 | Docker Compose e Nginx | Integrante 2 | 6, 7 |
| 9 | CI (`ci.yml`) | Integrante 2 | 5 |
| 10 | CD (`cd.yml`) | Integrante 2 | 8, 9 |
| 11 | Proteção da branch `main` (manual) | Integrante 2 | 9 |
| 12 | Data Lake e seed pela API | Integrante 3 | 4, 8 |
| 13 | Extração (`extrair_app.py`) | Integrante 3 | 12 |
| 14 | Carga do DW (`carregar_dw.py`) | Integrante 3 | 7, 13 |
| 15 | Data Mart (views) | Integrante 3 | 14 |
| 16 | README final e ensaio da demonstração | Todos | 0–15 |

Prompt padrão para qualquer etapa:

> Com base no README do MovieFlix Analytics (respeitando a seção "Regras gerais para a IA"), implemente **somente a Etapa N – <nome>**. Entregue o conteúdo completo de cada arquivo listado em "Arquivos" e, ao final, os comandos de validação.

---

### Etapa 0 — Repositório e esqueleto

**Objetivo:** criar o repositório com a estrutura de pastas e os arquivos de base.

**Arquivos:** `.gitignore`, `.env.example`, `README.md` (versão inicial), pastas da seção 4 (com `.gitkeep` onde estiverem vazias).

**Especificação:**
- `.gitignore` deve ignorar: `.env`, `backend/target/`, `.idea/`, `.vscode/`, `*.iml`, `data/etl/.venv/`, `__pycache__/`, `data/lake/users.csv`, `data/lake/ratings.csv`.
- `.env.example` com o conteúdo da seção 6.
- Repositório criado no GitHub com a branch `main`.

**Critérios de aceite:** a estrutura de pastas é igual à da seção 4, e o `.env` não aparece no `git status`.

**Prompt:** "Implemente a Etapa 0 – Repositório e esqueleto."

---

### Etapa 1 — Projeto Quarkus e configuração

**Objetivo:** gerar o projeto Maven e configurar os perfis de banco.

**Arquivos:** `backend/pom.xml`, `backend/src/main/resources/application.properties`.

**Especificação:**
- Projeto gerado em code.quarkus.io: Java 21, group `com.movieflix`, artifact `movieflix`, sem código de exemplo.
- Extensões:
  - `quarkus-rest-jackson`
  - `quarkus-hibernate-orm-panache`
  - `quarkus-jdbc-postgresql`
  - `quarkus-hibernate-validator`
  - `quarkus-smallrye-health`
- Dependências de teste (`<scope>test</scope>`):
  - `quarkus-junit5`
  - `rest-assured`
  - `quarkus-junit5-mockito`
  - `quarkus-jdbc-h2`
- `application.properties`:

```properties
# ---------- Produção / Docker (PostgreSQL) ----------
quarkus.datasource.db-kind=postgresql
quarkus.datasource.jdbc.url=jdbc:postgresql://localhost:5432/movieflix
quarkus.datasource.username=movieflix
quarkus.datasource.password=movieflix
quarkus.hibernate-orm.database.generation=update
quarkus.http.port=8080

# ---------- Testes (H2 em memória, sem PostgreSQL externo) ----------
%test.quarkus.datasource.db-kind=h2
%test.quarkus.datasource.jdbc.url=jdbc:h2:mem:movieflix;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS app
%test.quarkus.datasource.username=sa
%test.quarkus.datasource.password=
%test.quarkus.hibernate-orm.database.generation=drop-and-create
%test.quarkus.devservices.enabled=false
```

- No Docker, os valores de produção são sobrescritos por variáveis de ambiente (`QUARKUS_DATASOURCE_JDBC_URL` etc.), definidas na Etapa 8.
- Se a versão do Quarkus indicar `quarkus.hibernate-orm.database.generation` como depreciada, use a propriedade equivalente sugerida no log, com os mesmos valores.

**Critérios de aceite:** `mvn clean package -DskipTests` compila sem erros.

**Prompt:** "Implemente a Etapa 1 – Projeto Quarkus e configuração."

---

### Etapa 2 — Entidades e repositórios

**Objetivo:** mapear as tabelas do schema `app`.

**Arquivos:**
- `entity/`: `Filme.java`, `Usuario.java`, `Avaliacao.java`
- `repository/`: `FilmeRepository.java`, `UsuarioRepository.java`, `AvaliacaoRepository.java`

**Especificação:**
- Entidades JPA conforme a seção 5.1, com `@Table(schema = "app", name = "...")` e `@Column(name = "...")` explícitos.
- `Avaliacao` com `@ManyToOne(optional = false)` para `Usuario` (`@JoinColumn(name = "usuario_id")`) e para `Filme` (`@JoinColumn(name = "filme_id")`).
- Repositórios `@ApplicationScoped` implementando `PanacheRepository<T>`.
- `AvaliacaoRepository` com o método `List<Avaliacao> listarPorFilme(Long filmeId)`, ordenado por `id`.

**Critérios de aceite:** o projeto compila, e ao subir com PostgreSQL as tabelas `app.filme`, `app.usuario` e `app.avaliacao` são criadas com os nomes de coluna da seção 5.1.

**Prompt:** "Implemente a Etapa 2 – Entidades e repositórios."

---

### Etapa 3 — DTOs, services e exceções

**Objetivo:** implementar as regras de negócio.

**Arquivos:**
- `dto/`: os 7 records da seção 4
- `service/`: os 3 services
- `exception/`: `RecursoNaoEncontradoException.java`, `RecursoNaoEncontradoMapper.java`

**Especificação:**
- DTOs e validações conforme a seção 5.2. Cada response tem um método estático `from(Entidade)`.
- `FilmeService`:
  - `criar(FilmeRequest)`
  - `listar()`
  - `buscarPorId(Long)`, que lança 404 se o filme não existir
- `UsuarioService`:
  - `criar(UsuarioRequest)`
  - `listar()`
- `AvaliacaoService`:
  - `criar(AvaliacaoRequest)`: busca usuário e filme (404 se algum não existir), preenche `dataAvaliacao = LocalDateTime.now()` e persiste
  - `listar()`
  - `listarPorFilme(Long filmeId)`, que lança 404 se o filme não existir
- Métodos de escrita com `@Transactional`.
- `RecursoNaoEncontradoMapper`: `@Provider` que retorna 404 com `ErroResponse`.
- Mensagens de erro:
  - `"Filme {id} não encontrado"`
  - `"Usuário {id} não encontrado"`

**Critérios de aceite:** compila e os services não dependem de classes de `resource/`.

**Prompt:** "Implemente a Etapa 3 – DTOs, services e exceções."

---

### Etapa 4 — Resources REST

**Objetivo:** expor os endpoints da seção 5.3.

**Arquivos:** `resource/FilmeResource.java`, `resource/UsuarioResource.java`, `resource/AvaliacaoResource.java`.

**Especificação:**
- `@Path("/filmes")`, `@Path("/usuarios")` e `@Path("/avaliacoes")`, com `@Produces` e `@Consumes` em `application/json`.
- Os POST recebem o request com `@Valid` e retornam `Response.created(URI).entity(...)` (201 + `Location`).
- `GET /filmes/{id}/avaliacoes` fica em `FilmeResource` e chama `AvaliacaoService.listarPorFilme`.
- Os resources não acessam repositórios diretamente, apenas services.

**Critérios de aceite** (com `quarkus dev` ou `mvn quarkus:dev` e um PostgreSQL local):
- os exemplos `curl` da Etapa 8 funcionam com a porta 8080;
- nota 7 retorna 400;
- `filmeId` 999 retorna 404.

**Prompt:** "Implemente a Etapa 4 – Resources REST."

---

### Etapa 5 — Testes automatizados

**Objetivo:** garantir as coberturas mínimas sem PostgreSQL externo.

**Arquivos:** os 4 testes da seção 4.

**Coberturas obrigatórias:**

| Teste | Classe | Tipo |
|---|---|---|
| Cadastro de filme retorna 201 e o corpo com `id` | `FilmeResourceTest` | `@QuarkusTest` + REST Assured |
| Listagem de filmes retorna 200 e contém o filme criado | `FilmeResourceTest` | `@QuarkusTest` + REST Assured |
| Nota inválida (0 e 6) retorna 400 | `AvaliacaoResourceTest` | `@QuarkusTest` + REST Assured |
| Filme inexistente em `POST /avaliacoes` retorna 404 | `AvaliacaoResourceTest` | `@QuarkusTest` + REST Assured |
| Salvamento válido pelo service | `AvaliacaoServiceTest` | `@QuarkusTest` + `@InjectMock` nos repositórios (Mockito), verificando `persist` |
| Health check retorna `UP` | `HealthCheckTest` | `@QuarkusTest` + REST Assured em `/q/health/ready` |

**Regras:**
- Os testes criam os próprios dados via API e **não** assumem IDs fixos, exceto IDs inexistentes como `999999`.
- Nenhum teste pode depender da ordem de execução.

**Validação:**

```bash
cd backend
mvn clean verify
```

**Critérios de aceite:** todos os testes passam com o Docker **desligado**.

**Prompt:** "Implemente a Etapa 5 – Testes automatizados."

---

### Etapa 6 — Dockerfile do backend

**Objetivo:** gerar a imagem do backend sem exigir Java ou Maven na máquina de quem roda `docker compose up --build`.

**Arquivos:** `backend/Dockerfile`, `backend/.dockerignore`.

**Especificação (build multi-stage):**

```dockerfile
# Estágio 1: compila
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
RUN mvn -B package -DskipTests

# Estágio 2: executa (copia TODO o diretório quarkus-app)
FROM eclipse-temurin:21-jre
WORKDIR /deployments
COPY --from=build /build/target/quarkus-app/ ./
EXPOSE 8080
CMD ["java", "-jar", "quarkus-run.jar"]
```

- `.dockerignore`: `target/`, `.idea/`, `.vscode/`, `*.iml`.
- Os testes não rodam no build da imagem porque já rodam no CI e no CD.

**Validação:** `docker build -t movieflix-teste ./backend`

**Prompt:** "Implemente a Etapa 6 – Dockerfile do backend."

---

### Etapa 7 — Scripts SQL de inicialização

**Objetivo:** criar os schemas e as tabelas do DW na primeira inicialização do PostgreSQL.

**Arquivos:** `data/warehouse/01_schemas.sql`, `data/warehouse/02_dw_tabelas.sql`.

**Especificação:**
- A pasta `data/warehouse/` é montada em `/docker-entrypoint-initdb.d` (Etapa 8). Os scripts rodam em ordem alfabética e **só quando o volume está vazio**.
- `01_schemas.sql`:

```sql
CREATE SCHEMA IF NOT EXISTS app;
CREATE SCHEMA IF NOT EXISTS dw;
CREATE SCHEMA IF NOT EXISTS mart;
```

- `02_dw_tabelas.sql` (modelo estrela; as dimensões não guardam nome nem e-mail):

```sql
CREATE TABLE IF NOT EXISTS dw.dim_filme (
    filme_id     BIGINT PRIMARY KEY,
    titulo       VARCHAR(200) NOT NULL,
    genero       VARCHAR(50)  NOT NULL,
    ano          INT          NOT NULL,
    decada       INT          NOT NULL
);

CREATE TABLE IF NOT EXISTS dw.dim_usuario (
    usuario_id   BIGINT PRIMARY KEY,
    pais         VARCHAR(60)  NOT NULL,
    idade        INT          NOT NULL,
    faixa_etaria VARCHAR(10)  NOT NULL
);

CREATE TABLE IF NOT EXISTS dw.fato_avaliacao (
    avaliacao_id   BIGINT PRIMARY KEY,
    usuario_id     BIGINT   NOT NULL REFERENCES dw.dim_usuario (usuario_id),
    filme_id       BIGINT   NOT NULL REFERENCES dw.dim_filme (filme_id),
    nota           SMALLINT NOT NULL CHECK (nota BETWEEN 1 AND 5),
    data_avaliacao DATE     NOT NULL
);
```

- As tabelas do schema `app` **não** são criadas aqui, e sim pelo Hibernate.

**Prompt:** "Implemente a Etapa 7 – Scripts SQL de inicialização."

---

### Etapa 8 — Docker Compose e Nginx

**Objetivo:** subir o ambiente completo com um comando.

**Arquivos:** `docker-compose.yml`, `nginx/nginx.conf`.

**Especificação do `docker-compose.yml`:**

| Serviço | Configuração |
|---|---|
| `postgres` | `image: postgres:16`; variáveis `POSTGRES_DB/USER/PASSWORD` vindas do `.env`; `ports: "5432:5432"` (para o ETL); volumes `pgdata:/var/lib/postgresql/data` e `./data/warehouse:/docker-entrypoint-initdb.d:ro`; healthcheck com `pg_isready -U $${POSTGRES_USER} -d $${POSTGRES_DB}` (intervalo de 5s, 10 tentativas) |
| `backend` | `build: ./backend`; `image: ${DOCKERHUB_USERNAME}/movieflix:latest`; variáveis `QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://postgres:5432/${POSTGRES_DB}`, `QUARKUS_DATASOURCE_USERNAME=${POSTGRES_USER}` e `QUARKUS_DATASOURCE_PASSWORD=${POSTGRES_PASSWORD}`; `depends_on` do `postgres` com `condition: service_healthy`; **sem** portas publicadas |
| `nginx` | `image: nginx:alpine`; `ports: "80:80"`; volume `./nginx/nginx.conf:/etc/nginx/conf.d/default.conf:ro`; `depends_on: backend` |

Declarar o volume nomeado `pgdata`.

**`nginx/nginx.conf`:**

```nginx
server {
    listen 80;

    location / {
        proxy_pass http://backend:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    }
}
```

**Validação:**

```bash
cp .env.example .env
docker compose up --build -d
curl http://localhost/q/health/ready
curl -X POST http://localhost/filmes -H "Content-Type: application/json" \
  -d '{"titulo":"Matrix","genero":"Ficcao","ano":1999}'
curl -X POST http://localhost/usuarios -H "Content-Type: application/json" \
  -d '{"nome":"Ana Silva","email":"ana@exemplo.com","pais":"Brasil","idade":28}'
curl -X POST http://localhost/avaliacoes -H "Content-Type: application/json" \
  -d '{"usuarioId":1,"filmeId":1,"nota":5}'
```

No PowerShell, use `curl.exe` em vez de `curl`, ou rode os comandos no Git Bash.

| Comando | Efeito |
|---|---|
| `docker compose down` | Encerra os containers e mantém os dados |
| `docker compose down -v` | Encerra e **apaga todos os dados**; os scripts da Etapa 7 rodam de novo na próxima subida |

**Critérios de aceite:**
- o health check retorna 200 com `"status": "UP"`;
- a porta 8080 **não** fica acessível pelo host, somente a 80.

**Prompt:** "Implemente a Etapa 8 – Docker Compose e Nginx."

---

### Etapa 9 — CI (`ci.yml`)

**Objetivo:** rodar os testes em todo Pull Request para a `main`.

**Arquivo:** `.github/workflows/ci.yml`.

**Especificação:**
- `name: CI`; gatilho `pull_request` para a branch `main`.
- Um único job com o id **`build-test`**, usado como status check obrigatório.
- `runs-on: ubuntu-latest` e `defaults.run.working-directory: backend`.
- Steps:
  1. `actions/checkout@v4`
  2. `actions/setup-java@v4` com `distribution: temurin`, `java-version: '21'`, `cache: maven` e `cache-dependency-path: backend/pom.xml`
  3. `mvn -B clean verify`

**Critérios de aceite:** ao abrir um PR, o check `build-test` aparece e fica verde.

**Prompt:** "Implemente a Etapa 9 – CI."

---

### Etapa 10 — CD (`cd.yml`)

**Objetivo:** após o merge na `main`, testar, gerar a imagem, validar o ambiente com Compose e publicar no Docker Hub.

**Arquivo:** `.github/workflows/cd.yml`.

**Fluxo:**

```
testes -> build da imagem -> Compose -> smoke test -> Docker Hub
```

**Especificação:**
- `name: CD`; gatilho `push` na branch `main`.
- Job `test`: igual ao `build-test` do CI.
- Job `publish` (`needs: test`, `runs-on: ubuntu-latest`), com estes steps:
  1. `actions/checkout@v4`.
  2. Criar o `.env` a partir do `.env.example`, substituindo `DOCKERHUB_USERNAME` pelo secret.
  3. `docker compose up --build -d`.
  4. **Smoke test:** até 30 tentativas com intervalo de 5s em `curl -fs http://localhost/q/health/ready`, exigindo `"UP"` na resposta. Depois disso, `curl -fs http://localhost/filmes` deve retornar 200. Se falhar, executar `docker compose logs` e encerrar com erro.
  5. Login com `docker/login-action@v3`, usando os secrets `DOCKERHUB_USERNAME` e `DOCKERHUB_TOKEN`.
  6. Publicar a imagem com as duas tags:
     ```
     <usuario>/movieflix:${{ github.sha }}
     <usuario>/movieflix:latest
     ```
     (`docker tag` da imagem `:latest` gerada pelo Compose para `:${{ github.sha }}` e `docker push` das duas).
  7. Step final com `if: always()`: `docker compose down -v`.
- A imagem **só** é publicada se o smoke test passar.

**Critérios de aceite:**
- após o merge, o workflow CD fica verde;
- as duas tags aparecem em `https://hub.docker.com/r/<usuario>/movieflix`.

**Prompt:** "Implemente a Etapa 10 – CD."

---

### Etapa 11 — Proteção da branch `main` (manual, no GitHub)

Em *Settings → Branches → Add branch protection rule* (ou *Rulesets*), para a branch `main`:

- Exigir Pull Request antes do merge, com pelo menos 1 aprovação.
- Exigir status checks e selecionar **`build-test`**. O check só aparece na lista depois de rodar ao menos uma vez.
- Bloquear push direto e force push.

**Critério de aceite:** um `git push` direto na `main` é rejeitado.

---

### Etapa 12 — Data Lake e seed pela API

**Objetivo:** criar o catálogo bruto de filmes e popular a aplicação com dados fictícios.

**Arquivos:** `data/lake/movies.csv`, `data/etl/requirements.txt`, `data/etl/seed_api.py`.

**`movies.csv`:**
- Colunas: `movie_id,titulo,genero,ano`.
- Pelo menos 20 filmes **válidos**, com `movie_id` **contínuo de 1 a N** e pelo menos 5 gêneros e 4 décadas diferentes.
- Linhas "sujas" para demonstrar a limpeza. Elas **reutilizam IDs já existentes**, para não quebrar a sequência:
  - 2 duplicados exatos;
  - 1 linha com `genero` vazio;
  - 1 linha com `ano` inválido (ex.: `1700` ou `abc`).

**`requirements.txt`:** `pandas`, `SQLAlchemy`, `psycopg2-binary`, `requests`.

**`seed_api.py`:**
- Lê `API_URL` do ambiente (padrão `http://localhost`).
- Lê `../lake/movies.csv` e aplica a mesma limpeza de filmes da Etapa 14: mantém a primeira linha válida de cada `movie_id`.
- Faz POST dos filmes **em ordem de `movie_id`** e avisa se o `id` retornado for diferente do `movie_id`.
- Cria 10 usuários fictícios (nomes, e-mails `@exemplo.com`, pelo menos 4 países e idades variadas, de 16 a 70 anos).
- Cria cerca de 60 avaliações com `random.seed(42)`, incluindo pelo menos 3 em que o mesmo usuário avalia o mesmo filme duas vezes.
- Imprime um resumo com a quantidade criada de cada tipo.
- **Pré-requisito:** banco recém-criado (`docker compose down -v` e `docker compose up --build -d`), para que os IDs comecem em 1.

**Validação:**

```bash
cd data/etl
python -m venv .venv
# Windows: .venv\Scripts\activate    |    Linux/macOS: source .venv/bin/activate
pip install -r requirements.txt
python seed_api.py
```

**Prompt:** "Implemente a Etapa 12 – Data Lake e seed pela API."

---

### Etapa 13 — Extração (`extrair_app.py`)

**Objetivo:** levar os dados operacionais para o Data Lake em CSV.

**Arquivo:** `data/etl/extrair_app.py`.

**Especificação:**
- Lê `DW_URL` do ambiente, com o padrão da seção 6.
- Consulta `app.usuario` e grava `../lake/users.csv` com as colunas `user_id,nome,email,pais,idade`.
- Consulta `app.avaliacao` e grava `../lake/ratings.csv` com as colunas `rating_id,user_id,movie_id,nota,data_avaliacao`.
- O `movies.csv` **não** é gerado aqui; ele é o catálogo da Etapa 12.
- Imprime o caminho e a quantidade de linhas de cada arquivo.

**Validação:** `python extrair_app.py` e abrir os CSVs em `data/lake/`.

**Prompt:** "Implemente a Etapa 13 – Extração."

---

### Etapa 14 — Carga do DW (`carregar_dw.py`)

**Objetivo:** limpar, transformar e carregar o modelo estrela.

**Arquivo:** `data/etl/carregar_dw.py`.

**Limpeza e transformação (pandas):**

| Dado | Regras |
|---|---|
| Filmes (`movies.csv`) | Remover linhas com `titulo`, `genero` ou `ano` nulos ou vazios. `ano` deve ser numérico entre 1888 e 2100. Aplicar `strip` nos textos. Remover duplicados por `movie_id`, mantendo o primeiro. Criar `decada = (ano // 10) * 10`. |
| Usuários (`users.csv`) | Remover nulos em `user_id`, `pais` e `idade`. `idade` entre 1 e 120. Remover duplicados por `user_id`. Criar `faixa_etaria` com as faixas `<18`, `18-24`, `25-34`, `35-44`, `45-59` e `60+`. Descartar `nome` e `email`. |
| Avaliações (`ratings.csv`) | `nota` inteira entre 1 e 5. Descartar referências a usuário ou filme inexistentes após a limpeza. Para o mesmo par (`user_id`, `movie_id`), manter só a avaliação mais recente. Converter `data_avaliacao` para data. |

**Carga:**
- Carga completa e idempotente, numa única transação:
  1. `TRUNCATE dw.fato_avaliacao, dw.dim_usuario, dw.dim_filme;`
  2. inserir as dimensões;
  3. inserir o fato.
- Renomear as colunas para os nomes da Etapa 7: `movie_id` vira `filme_id`, `user_id` vira `usuario_id` e `rating_id` vira `avaliacao_id`.
- Imprimir um relatório por tabela com as linhas lidas, descartadas (com o motivo) e carregadas.

**Validação:**

```bash
python carregar_dw.py
docker compose exec postgres psql -U movieflix -d movieflix -c "SELECT COUNT(*) FROM dw.fato_avaliacao;"
```

**Critérios de aceite:**
- rodar duas vezes seguidas produz o mesmo resultado;
- o relatório mostra os descartes das linhas sujas.

**Prompt:** "Implemente a Etapa 14 – Carga do DW."

---

### Etapa 15 — Data Mart (views)

**Objetivo:** criar as cinco views analíticas.

**Arquivo:** `data/mart/03_mart_views.sql`, usando `CREATE OR REPLACE VIEW` e médias com `ROUND(AVG(nota)::numeric, 2)`.

| View | Colunas | Regra |
|---|---|---|
| `mart.media_por_genero` | `genero, qtd_avaliacoes, media_nota` | Ordenar por `media_nota` decrescente |
| `mart.ranking_filmes` | `posicao, titulo, genero, qtd_avaliacoes, media_nota` | Apenas filmes com pelo menos 2 avaliações (`HAVING COUNT(*) >= 2`). `posicao = RANK() OVER (ORDER BY media_nota DESC, qtd_avaliacoes DESC)` |
| `mart.avaliacoes_por_pais` | `pais, qtd_avaliacoes, media_nota` | Ordenar por `qtd_avaliacoes` decrescente |
| `mart.genero_por_faixa_etaria` | `faixa_etaria, genero, qtd_avaliacoes, media_nota` | Ordenar por `faixa_etaria`, depois por `qtd_avaliacoes` decrescente |
| `mart.media_por_decada` | `decada, qtd_avaliacoes, media_nota` | Ordenar por `decada` |

**Aplicação** (Bash; no Windows, use o Git Bash):

```bash
docker compose exec -T postgres psql -U movieflix -d movieflix < data/mart/03_mart_views.sql
```

**Consultas:**

```bash
docker compose exec postgres psql -U movieflix -d movieflix -c "SELECT * FROM mart.media_por_genero;"
docker compose exec postgres psql -U movieflix -d movieflix -c "SELECT * FROM mart.ranking_filmes;"
docker compose exec postgres psql -U movieflix -d movieflix -c "SELECT * FROM mart.avaliacoes_por_pais;"
docker compose exec postgres psql -U movieflix -d movieflix -c "SELECT * FROM mart.genero_por_faixa_etaria;"
docker compose exec postgres psql -U movieflix -d movieflix -c "SELECT * FROM mart.media_por_decada;"
```

**Prompt:** "Implemente a Etapa 15 – Data Mart."

---

### Etapa 16 — README final e ensaio da demonstração

**Objetivo:** substituir este documento de especificação por um README de uso do projeto e ensaiar a apresentação.

**Arquivo:** `README.md` com:
- descrição;
- arquitetura;
- tecnologias;
- como rodar;
- endpoints;
- testes;
- CI/CD (com o link do Docker Hub);
- pipeline de dados;
- equipe;
- problemas comuns.

**Critério de aceite:** o roteiro da seção 9 executa do início ao fim sem erros, partindo de `docker compose down -v`.

**Prompt:** "Implemente a Etapa 16 – gere o README.md final do projeto já implementado."

---

## 8. Fluxo Git

O projeto usa Trunk-Based Development com Pull Requests:

```
feature/<etapa> -> push -> Pull Request -> CI (build-test) -> aprovação -> merge na main -> CD
```

- Branches de curta duração, de preferência uma por etapa (ex.: `feature/etapa-04-resources`).
- Push direto na `main` bloqueado (Etapa 11).

---

## 9. Roteiro de demonstração

1. Mostrar a estrutura do repositório e a proteção da branch `main`.
2. Criar uma branch pequena e abrir um Pull Request.
3. Mostrar o CI executando os testes (aba *Actions* e check no PR).
4. Aprovar e fazer o merge.
5. Mostrar o CD publicando as tags do SHA e `latest` no Docker Hub.
6. `docker compose down -v` e `docker compose up --build -d`.
7. Consultar o health check pela porta 80.
8. Executar `seed_api.py` e mostrar `GET /filmes` e `GET /avaliacoes`.
9. Executar `extrair_app.py` e mostrar os CSVs do Data Lake.
10. Executar `carregar_dw.py`, mostrar o relatório de limpeza e consultar as tabelas do DW.
11. Aplicar as views do Data Mart e interpretar os resultados.

---

## 10. Problemas comuns

| Problema | Solução |
|---|---|
| `schema "app" does not exist` | O volume já existia antes dos scripts. Rode `docker compose down -v` e suba de novo. |
| Nginx retorna 502 | O backend ainda está iniciando. Aguarde e consulte `docker compose logs backend`. |
| CI tenta conectar ao PostgreSQL | Confira o perfil `%test` (H2, `INIT=CREATE SCHEMA IF NOT EXISTS app`, `devservices.enabled=false`). |
| Push no Docker Hub falha | Confira os secrets `DOCKERHUB_USERNAME` (minúsculo) e `DOCKERHUB_TOKEN`. |
| ETL descarta muitas avaliações | O banco não estava vazio antes do seed e os IDs não começaram em 1. Recrie com `down -v` e rode o seed de novo. |
| Erro de autenticação no ETL | Confira `DW_URL` (usuário, senha, host `localhost` e porta 5432) e se o `postgres` está rodando. |
| `curl` no PowerShell com erro de parâmetros | Use `curl.exe` ou o Git Bash. |
| Check `build-test` não aparece na proteção da branch | O workflow precisa rodar uma vez antes (abra um PR). |

---

## 11. Fora do escopo

O projeto **não** deve incluir:

- Microsserviços
- Kafka, RabbitMQ ou Redis
- Kubernetes
- Frontend separado
- Autenticação JWT
- Deploy obrigatório em nuvem

O Docker Hub armazena as imagens; ele não executa a aplicação.

---

## 12. Prazo e entrega

- **Prazo:** 25 de dezembro de 2026, até as 23:59.
- **Entrega:** repositório GitHub + demonstração prática + envio por e-mail para raoni@srelabs.cloud.
- **Título sugerido do e-mail:** Nome completo + Projeto final.
