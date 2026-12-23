# MovieFlix Analytics

Aplicação para cadastrar filmes, usuários e avaliações e analisar esses dados.
Use somente dados fictícios de usuários e avaliações.
Consultar resultados na pasta PRINTS_RESULTADO

## Como o projeto funciona

```text
Cliente → Nginx :80 → API Quarkus :8080 → PostgreSQL :5432
                                            └─ schema app
app → extração → CSVs no Data Lake → limpeza e carga → schema dw → views no schema mart
```

- **API:** cadastra e consulta filmes, usuários e avaliações no schema `app`.
- **Data Lake:** armazena o catálogo `movies.csv` e os CSVs extraídos da aplicação.
- **Data Warehouse (`dw`):** reúne dimensões de filmes e usuários e fatos de
  avaliações para análise.
- **Data Mart (`mart`):** contém views para consultar os dados do DW.

O backend usa Java 21, Quarkus 3, Jakarta REST e Hibernate ORM/Panache. O banco
é PostgreSQL 16; os scripts de dados usam Python, pandas e SQLAlchemy.

## Pré-requisitos

- Docker com Docker Compose, iniciado.
- Python 3.12, `pip` e suporte a ambientes virtuais para executar o pipeline de
  dados no computador.
- `curl` para os exemplos de API.
- Java 21 e Maven apenas para compilar ou testar o backend fora do Docker.

Os comandos abaixo são para **Ubuntu/Bash**, a partir da raiz do projeto, salvo
indicação em contrário. Se seu usuário precisar de `sudo` para acessar o Docker,
adicione-o antes dos comandos `docker`. No Windows, veja também o
[README do backend](backend/README.md).

## Passo 1 — Configurar o ambiente

Na pasta que contém `docker-compose.yml`, crie o arquivo local de configuração:

```bash
cp -n .env.example .env
nano .env
```

Ajuste, se necessário, `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` e
`DOCKERHUB_USERNAME`. Este último compõe o nome da imagem local; use um nome
válido em letras minúsculas. **Não coloque token do Docker Hub nesse arquivo nem
versione credenciais reais.** `cp -n` preserva um `.env` já existente.

As portas **80** e **5432** precisam estar disponíveis. Se criou anteriormente
um contêiner PostgreSQL avulso chamado `movieflix-postgres`, pare-o para liberar
a porta, se estiver em uso:

```bash
docker stop movieflix-postgres
```

O banco do Compose usa outro volume: dados do contêiner avulso não são copiados
automaticamente.

## Passo 2 — Iniciar aplicação e banco

```bash
docker compose up --build -d
docker compose ps
docker compose logs -f backend
```

O Compose cria os contêineres PostgreSQL, backend e Nginx. Na primeira
inicialização de um **volume vazio**, o PostgreSQL executa os scripts de
`data/warehouse`, criando os schemas e as tabelas `dw`; o Hibernate cria as
tabelas `app` quando o backend inicia. Em um volume já existente, esses scripts
de inicialização não são reaplicados automaticamente.

Aguarde o backend iniciar e pressione `Ctrl+C` para sair dos logs. Confira a
prontidão:

```bash
curl -fsS http://localhost/q/health/ready
```

A resposta deve conter `"status":"UP"`. O Nginx recebe a chamada na porta 80;
a porta 8080 do backend permanece interna à rede do Compose.

## Passo 3 — Preparar Python

Na raiz do projeto:

```bash
cd data/etl
python3 -m venv .venv
source .venv/bin/activate
python -m pip install -r requirements.txt
```

Os próximos comandos Python devem ser executados nessa pasta, com o ambiente
virtual ativado. Para sair dele ao terminar, use `deactivate`.

Os scripts Python leem `API_URL` e `DW_URL` de **variáveis de ambiente do
terminal**, não carregam o `.env` automaticamente. Os padrões correspondem à
configuração local de exemplo. Se você alterou as credenciais ou os endereços,
configure-os no terminal antes de executar os scripts:

```bash
export API_URL='http://localhost'
export DW_URL='postgresql+psycopg2://movieflix:movieflix@localhost:5432/movieflix'
```

Substitua os valores pelos da sua instalação. Caracteres especiais em usuário
ou senha precisam ser codificados na URL; evite expor credenciais reais no
histórico do terminal.

## Passo 4 — Popular a aplicação pela API

A seed exige banco **recém-criado**, sem filmes, usuários ou avaliações, e IDs
de filmes começando em 1. Não cadastre dados manualmente antes dela.

```bash
python seed_api.py
```

O script limpa o catálogo, cadastra 25 filmes, 10 usuários e 60 avaliações
fictícias pela API e avisa se um ID gerado divergir do ID do catálogo. Para o
ETL relacionar corretamente avaliações e filmes, os IDs devem coincidir. Se a
seed falhar durante a execução, registros já criados permanecem no banco; ela
não é uma transação única nem deve ser executada novamente em banco preenchido.

**Atenção:** `docker compose down -v` apaga o volume do Compose e **todos os
dados** nele armazenados. Só use esse comando se realmente quiser recriar o banco;
não é necessário para uma primeira execução com volume novo.

## Passo 5 — Extrair os dados para o Data Lake

Ainda em `data/etl`:

```bash
python extrair_app.py
```

O script lê `app.usuario` e `app.avaliacao` e gera, respectivamente,
`data/lake/users.csv` e `data/lake/ratings.csv`. O catálogo `movies.csv` não é
alterado. Os arquivos gerados contêm dados de usuários; mantenha-os fora do Git.

## Passo 6 — Limpar e carregar o DW

Ainda em `data/etl`:

```bash
python carregar_dw.py
```

O script lê os três CSVs do Lake, remove registros inválidos, cria década e
faixa etária e carrega `dw.dim_filme`, `dw.dim_usuario` e `dw.fato_avaliacao`.
Para cada par usuário/filme, mantém a avaliação mais recente; em empate, usa o
maior ID. Ao final, informa linhas lidas, descartadas e carregadas.

**A carga substitui todos os dados dessas três tabelas do DW**, em uma única
transação. Confira `DW_URL` antes de executá-la e use apenas o banco de destino
pretendido. Executar novamente com os mesmos CSVs produz a mesma carga.

## Passo 7 — Criar e consultar as views

Volte à raiz do projeto e aplique o SQL:

```bash
cd ../..
docker compose exec -T postgres sh -c 'exec psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB"' < data/mart/03_mart_views.sql
```

Consulte as cinco views:

```bash
docker compose exec postgres sh -c 'exec psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "SELECT * FROM mart.media_por_genero;"'
docker compose exec postgres sh -c 'exec psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "SELECT * FROM mart.ranking_filmes;"'
docker compose exec postgres sh -c 'exec psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "SELECT * FROM mart.avaliacoes_por_pais;"'
docker compose exec postgres sh -c 'exec psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "SELECT * FROM mart.genero_por_faixa_etaria;"'
docker compose exec postgres sh -c 'exec psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "SELECT * FROM mart.media_por_decada;"'
```

As views mostram o conteúdo atual do DW. Após novas avaliações, execute
novamente a extração e a carga para que elas apareçam nas análises.

## API e consultas ao banco

| Método     | Endpoint                  | Operação                      |
| ---------- | ------------------------- | ----------------------------- |
| POST / GET | `/filmes`                 | Cadastrar / listar filmes     |
| GET        | `/filmes/{id}`            | Buscar filme                  |
| GET        | `/filmes/{id}/avaliacoes` | Listar avaliações de um filme |
| POST / GET | `/usuarios`               | Cadastrar / listar usuários   |
| POST / GET | `/avaliacoes`             | Cadastrar / listar avaliações |
| GET        | `/q/health/ready`         | Verificar prontidão           |

Após executar a seed, por exemplo:

```bash
curl -fsS http://localhost/filmes
curl -fsS http://localhost/usuarios
curl -fsS http://localhost/avaliacoes
```

Os corpos JSON e exemplos de cadastro estão no
[README do backend](backend/README.md).

Para abrir o terminal PostgreSQL:

```bash
docker compose exec postgres sh -c 'exec psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"'
```

Dentro do `psql`, use `\dt app.*`, `\dt dw.*` ou
`SELECT * FROM mart.media_por_genero;`. Saia com `\q`.

## Testes

Para testar o backend fora do Docker, com Java 21 e Maven:

```bash
cd backend
java -version
mvn -version
mvn clean verify
cd ..
```

Confirme que `mvn -version` mostra Java 21. Os testes usam H2 em memória.
Para executar os testes dos scripts de dados, com o ambiente virtual ativado:

```bash
python -m unittest discover -s data/etl/tests -v
```

## CI/CD

Um Pull Request para `main` executa o CI e o check `build-test`. Um push na
`main` dispara o CD: testes, build, smoke test com Compose e publicação da
imagem no Docker Hub com tags `latest` e o SHA do commit.

No GitHub, configure em **Settings → Secrets and variables → Actions → Secrets**
os secrets `DOCKERHUB_USERNAME` e `DOCKERHUB_TOKEN`. O token precisa de permissão
de leitura e escrita no repositório de imagens. A imagem publicada fica em
`https://hub.docker.com/r/<usuario>/movieflix`. A proteção da branch e a
configuração dos secrets são feitas manualmente no GitHub.

## Parar, reiniciar e diagnosticar

Na raiz do projeto:

```bash
docker compose ps
docker compose logs backend
docker compose logs postgres
docker compose down
docker compose up -d
```

`down` mantém o volume e os dados. Se a API retornar `502`, aguarde a
inicialização e confira os logs. Se o schema `dw` estiver ausente em um volume
antigo, verifique a inicialização do banco: os scripts automáticos só rodam em
volume novo. Uma carga de seed com IDs divergentes indica que o banco não estava
recém-criado; confira os dados antes de continuar o ETL.

Consulte a [especificação do projeto](README_PROJETO_FINAL_revisado.md) para
mais detalhes.
