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

Veja [a especificacao](README_PROJETO_FINAL_revisado.md).
