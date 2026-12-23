# Backend MovieFlix Analytics

API REST para cadastrar filmes e usuários e registrar avaliações de filmes.
Esses dados formam a base operacional do MovieFlix Analytics, projeto que também
prevê uma arquitetura analítica com Data Lake, Data Warehouse e Data Mart.
Utilize somente dados fictícios de usuários e avaliações.

O backend usa Java 21, Quarkus 3, Jakarta REST, Hibernate ORM com Panache e
PostgreSQL. Os testes usam H2 em memória. O código em `br.com.movieflix` está
organizado em `application` (HTTP e composição), `domain` (regras e portas) e
`infra` (persistência e integrações técnicas).

## Executar localmente

Pré-requisitos: Java 21, Maven e PostgreSQL. Crie o banco `movieflix` e, nele,
o schema `app`:

```sql
CREATE SCHEMA IF NOT EXISTS app;
```

Por padrão, a aplicação usa `localhost:5432`, banco `movieflix`, usuário
`movieflix` e senha local de exemplo `movieflix`. Para usar outra conexão,
configure `QUARKUS_DATASOURCE_JDBC_URL`, `QUARKUS_DATASOURCE_USERNAME` e
`QUARKUS_DATASOURCE_PASSWORD` como variáveis de ambiente. Não versione
credenciais reais.

No diretório `backend`, execute:

```powershell
mvn quarkus:dev
```

A API fica disponível em `http://localhost:8080`. O Hibernate cria ou atualiza
as tabelas no schema `app`.

## Endpoints

Os endpoints recebem e retornam JSON. Nos exemplos, substitua `{id}` pelo
identificador retornado no cadastro.

| Método | Caminho | Descrição |
|---|---|---|
| POST | `/filmes` | Cadastrar filme |
| GET | `/filmes` | Listar filmes por ID |
| GET | `/filmes/{id}` | Buscar filme |
| GET | `/filmes/{id}/avaliacoes` | Listar avaliações de um filme |
| POST | `/usuarios` | Cadastrar usuário |
| GET | `/usuarios` | Listar usuários por ID |
| POST | `/avaliacoes` | Cadastrar avaliação |
| GET | `/avaliacoes` | Listar avaliações por ID |
| GET | `/q/health/ready` | Verificar disponibilidade da aplicação e do banco |

### Cadastrar filme

`POST /filmes`

```json
{
  "titulo": "Matrix",
  "genero": "Ficcao",
  "ano": 1999
}
```

`titulo` e `genero` são obrigatórios e aceitam até 200 e 50 caracteres,
respectivamente. `ano` é obrigatório e deve estar entre 1888 e 2100.

### Cadastrar usuário

`POST /usuarios`

```json
{
  "nome": "Ana Silva",
  "email": "ana@exemplo.com",
  "pais": "Brasil",
  "idade": 28
}
```

Todos os campos são obrigatórios. `nome`, `email` e `pais` aceitam até 100,
150 e 60 caracteres, respectivamente; `email` deve ter formato válido e
`idade` deve estar entre 1 e 120.

### Cadastrar avaliação

`POST /avaliacoes`

```json
{
  "usuarioId": 1,
  "filmeId": 1,
  "nota": 5
}
```

Use IDs de usuário e filme existentes. Todos os campos são obrigatórios e a
nota deve estar entre 1 e 5. Um usuário pode avaliar o mesmo filme mais de uma
vez. A data da avaliação é definida pela aplicação.

### Exemplo em PowerShell

Com a API em execução, este exemplo cadastra os registros e usa os IDs
retornados para criar a avaliação:

```powershell
$base = 'http://localhost:8080'
$filme = Invoke-RestMethod -Method Post -Uri "$base/filmes" -ContentType 'application/json' `
  -Body (@{ titulo = 'Matrix'; genero = 'Ficcao'; ano = 1999 } | ConvertTo-Json)
$usuario = Invoke-RestMethod -Method Post -Uri "$base/usuarios" -ContentType 'application/json' `
  -Body (@{ nome = 'Ana Silva'; email = 'ana@exemplo.com'; pais = 'Brasil'; idade = 28 } | ConvertTo-Json)
$avaliacao = Invoke-RestMethod -Method Post -Uri "$base/avaliacoes" -ContentType 'application/json' `
  -Body (@{ usuarioId = $usuario.id; filmeId = $filme.id; nota = 5 } | ConvertTo-Json)
Invoke-RestMethod -Uri "$base/filmes/$($filme.id)/avaliacoes"
```

## Respostas e erros

- Um cadastro válido retorna **201**, o objeto criado com `id` e o cabeçalho
  `Location`. A resposta de avaliação também inclui `dataAvaliacao`.
- As consultas retornam **200**; listagens sem resultados retornam uma lista
  vazia.
- Dados inválidos retornam **400**. Filme ou usuário referenciado inexistente
  retorna **404**. Por exemplo:

```json
{
  "status": 404,
  "mensagem": "Filme 999999 não encontrado"
}
```

## Testes

No diretório `backend`, execute:

```powershell
mvn clean verify
```

Os testes usam H2 em memória e não precisam de PostgreSQL ou Docker. Para mais
contexto, consulte o [README do projeto](../README.md) e a
[especificação](../README_PROJETO_FINAL_revisado.md).
