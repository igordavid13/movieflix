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

O Compose, os scripts analiticos e os pipelines pertencem a etapas posteriores.
Veja [a especificacao](README_PROJETO_FINAL_revisado.md).
