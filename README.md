# MovieFlix Analytics

Aplicacao de cadastro de filmes, usuarios e avaliacoes, com backend Quarkus 3 e Java 21.
Os dados de usuarios e avaliacoes devem ser ficticios.

## Backend

Para executar os testes com H2 em memoria, sem PostgreSQL ou Docker:

```powershell
cd backend
mvn clean verify
```

Para executar a API em desenvolvimento, configure um PostgreSQL local com banco,
usuario e senha `movieflix`, crie o schema `app` e execute `mvn quarkus:dev`
no diretorio `backend`. As configuracoes de conexao podem ser sobrescritas por
variaveis de ambiente do Quarkus.

Endpoints disponiveis: `POST` e `GET /filmes`, `GET /filmes/{id}`,
`GET /filmes/{id}/avaliacoes`, `POST` e `GET /usuarios`, `POST` e
`GET /avaliacoes`, e `GET /q/health/ready`.

## Dados ficticios de desenvolvimento

O arquivo [data/seed_app.sql](data/seed_app.sql) insere 30 filmes, 30 usuarios
e 90 avaliacoes ficticias nas tabelas `app`. Execute-o manualmente somente em
bancos de desenvolvimento, depois de iniciar o backend e criar as tabelas.
Ele nao apaga dados nem preenche o DW. Execucoes repetidas nao duplicam registros
identicos da carga; registros alterados podem ser inseridos novamente.

Com os servicos do Docker Compose iniciados, na raiz do projeto no Ubuntu:

```bash
sudo docker compose exec -T postgres sh -c 'exec psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB"' < data/seed_app.sql
```

Omitir `sudo` se seu usuario tiver permissao para usar o Docker.

### Catalogo e seed pela API

A seed [data/etl/seed_api.py](data/etl/seed_api.py) usa o catalogo
[data/lake/movies.csv](data/lake/movies.csv), incluindo linhas invalidas e
duplicadas para demonstrar a limpeza. Ela exige uma API disponivel e um banco
recem-criado, sem filmes, usuarios ou avaliacoes. Nao execute a carga SQL acima
antes desta seed. Nenhum dado e apagado automaticamente.

No Ubuntu, com Python 3 e o ambiente Compose em execucao:

```bash
cd data/etl
python3 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
python seed_api.py
```

O endereco padrao e `http://localhost`; defina `API_URL` para usar outro.
O script cria 10 usuarios e 60 avaliacoes e avisa se o ID gerado de um filme
divergir do ID do catalogo. Uma falha durante a carga pode deixar registros
parciais no banco.

### Extracao e carga do Data Warehouse

Com as dependencias Python instaladas e o PostgreSQL acessivel, execute a partir
de `data/etl`:

```bash
python extrair_app.py
python carregar_dw.py
```

`DW_URL` configura a conexao; o padrao local e
`postgresql+psycopg2://movieflix:movieflix@localhost:5432/movieflix`.
A extracao gera `data/lake/users.csv` e `data/lake/ratings.csv`; o catalogo
`movies.csv` nao e alterado. A carga limpa os CSVs e **substitui todos os dados**
das tres tabelas `dw` em uma transacao. Use apenas o banco de destino pretendido.
Para um mesmo usuario e filme, o DW conserva somente a avaliacao mais recente;
em empate, a de maior ID. O script apresenta as quantidades e os descartes.

### Views analiticas

Aplique [data/mart/03_mart_views.sql](data/mart/03_mart_views.sql) apos criar os
schemas e as tabelas do DW. Na raiz do projeto, no Ubuntu:

```bash
sudo docker compose exec -T postgres sh -c 'exec psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB"' < data/mart/03_mart_views.sql
```

Consulte, por exemplo, `SELECT * FROM mart.ranking_filmes;`. As views refletem
os dados atualmente carregados no DW; execute o ETL novamente para atualiza-los.

Veja [a especificacao](README_PROJETO_FINAL_revisado.md).
