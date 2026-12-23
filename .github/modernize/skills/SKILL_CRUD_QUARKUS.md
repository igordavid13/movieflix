---
name: crud-quarkus-em-camadas
description: "Orienta a criacao e manutencao de CRUD e consultas em Quarkus com Jakarta REST, CDI e Hibernate ORM, nas camadas application, domain e infra. Use ao implementar listagem, busca com filtros, inclusao, alteracao ou exclusao, validacoes, chaves compostas, sequences, massa de desenvolvimento e testes HTTP com persistencia. Nao define regras de negocio de um projeto especifico nem exige implementar todas as operacoes."
---

# CRUD Quarkus em camadas

## Objetivo e escopo

Implementar somente as operacoes solicitadas, preservando o contrato da API e a
separacao entre transporte, negocio e persistencia. Complementa a skill
[arquitetura-java-em-camadas](../arquitetura-java-em-camadas/SKILL.md) com cuidados
praticos de Quarkus. Pode ser reutilizada em projetos com estrutura equivalente,
sem depender de nomes de entidades, tabelas, organizacoes ou regras locais.

Nao transforme decisoes de uma funcionalidade em padroes universais: AND/OR,
escopo de entidade, normalizacao, tamanho dos campos, codigo HTTP para busca
vazia e estrategia de geracao de chave precisam vir do contrato.

## 1. Reconhecer o projeto antes de editar

- Leia instrucoes locais, manifesto, configuracao e um fluxo funcional completo.
- Identifique versao do Java, BOM do Quarkus, extensoes REST/JSON, ORM, driver,
  ferramenta de build, perfis, tratamento de erros e testes existentes.
- Confirme o modelo do banco: tabela, schema, colunas, tipos, comprimentos,
  nulabilidade, chave completa, geracao de identificador e conversores.
- Use o mapeamento existente como evidencia; nao altere uma tabela legada para
  facilitar o endpoint sem autorizacao.
- Diferencie implementacao funcional de stubs e defeitos. Nao copie metodos
  vazios, dependencias invertidas ou tratamentos silenciosos como convencao.
- Nao troque EntityManager por Panache, nem o contrario, sem necessidade.
  PanacheEntity pressupoe um identificador herdado; nao o imponha a uma chave
  composta ou a outro modelo de identificacao.

## 2. Estrutura e fluxo de referencia

Preserve os nomes locais, inclusive variacoes como input/output ou inPort/outPort
e persistence/entity ou schema/schema. Nao renomeie pacotes para seguir a skill.

```text
application/
  controller/                 endpoints Jakarta REST
    request/                  contrato de entrada HTTP
    response/                 contrato de saida HTTP
  producer/                   composicao CDI dos casos de uso
  error/                      contrato de erro da API
domain/
  entity/                     modelos e invariantes de negocio
  usecase/                    contratos, implementacoes, entradas e saidas
  repository/                 portas de persistencia
  exception/                  falhas esperadas de negocio e validacao
infra/
  repository/                 adaptadores ORM
  schema/
    schema/                   entidades JPA
    id/                       identificadores compostos
    mapper/                   conversao persistencia/dominio
    converter/                conversao de valores de coluna
```

Fluxo: request -> caso de uso -> interface de repositorio -> adaptador ORM ->
modelo de dominio retornado -> response.

- Controller nao executa SQL nem retorna entidade JPA.
- Dominio nao importa REST, CDI, JPA ou classes da infraestrutura.
- Casos de uso recebem dependencias pelo construtor; producers CDI fazem a
  montagem quando esse for o padrao adotado.
- Reutilize mappers existentes, respeitando se sao estaticos ou injetaveis.
- O contrato de escrita deve permitir recuperar o estado persistido quando a
  resposta exige codigo gerado, defaults do banco ou outros valores calculados.
- Nao expanda uma interface CRUD generica com operacoes sem implementacao apenas
  para completar uma lista. Em chaves compostas, nao trate um componente como
  identificador unico; preserve compatibilidade dos contratos existentes.

## 3. Fixar o contrato antes da implementacao

Registre as decisoes na documentacao existente da funcionalidade. Pergunte apenas
o que nao estiver definido e mudar comportamento relevante.

| Tema | Decisoes a confirmar |
| --- | --- |
| Rota | Verbo, caminho, root-path, versao e nomes exatos dos parametros |
| Identidade | Chave simples/composta; gerada ou informada; escopo organizacional |
| Autorizacao | Quem pode consultar/escrever e qual escopo pode acessar |
| Texto | Obrigatorio, trim/strip, caixa, acentos, limites e branco versus null |
| Busca | Exata/parcial; AND/OR; filtros ausentes; `%` e `_` literais ou curingas |
| Colecao | Lista versus objeto; ordenacao estavel; paginacao conforme volume |
| Ausencia | Listagem vazia, busca filtrada vazia e recurso individual inexistente |
| Duplicidade | Campos, normalizacao, escopo e garantia sob concorrencia |
| Escrita | Campos alteraveis, auditoria, retorno e codigos HTTP |
| Exclusao | Fisica/logica, referencias e comportamento para item ausente |

Uma busca por parte da chave composta pode encontrar varios registros. Nao
converta seu retorno em objeto unico sem garantia de unicidade.

## 4. Consultas e contrato HTTP

- Use JPQL/SQL parametrizado; nunca concatene valores recebidos em consultas.
- Para filtros opcionais, combine os predicados conforme o contrato. Em uma
  busca AND, um filtro ausente nao restringe os demais; dois presentes devem ser
  satisfeitos pelo mesmo registro.
- Normalize a entrada uma vez. Nao transforme filtro invalido em consulta ampla
  por meio de um fallback silencioso.
- Para busca parcial literal, use uma funcao adequada ou escape os curingas de
  LIKE conforme o banco. Teste `%` e `_` explicitamente.
- Defina ordenacao deterministica, incluindo desempate pela chave completa.
- Aplique o escopo autorizado no servidor; nao aceite um filtro do cliente como
  prova de permissao. Consulta entre entidades exige permissao e contrato.
- Nomes desconhecidos de query parameters podem ser ignorados pelo framework.
  Um nome digitado incorretamente pode retirar um filtro sem gerar erro.
  Documente os nomes e, se o contrato exigir rejeicao, implemente-a explicitamente.
- Nao retorne uma string no lugar de uma lista vazia. Se o contrato escolher erro,
  use o envelope JSON de erro e o status acordado, sem alterar a forma do sucesso.

No diagnostico de 405, confira verbo, rota completa, root-path e versao em execucao.
Em comportamento aparentemente incorreto, confira primeiro a URL e os parametros
efetivamente recebidos antes de mudar a regra da consulta.

## 5. Validacao, duplicidade e transacao

- Valide obrigatoriedade, branco e comprimentos com a normalizacao contratada.
  Nao reutilize um validador alfanumerico para um campo de texto livre.
- Bean Validation no transporte pode complementar, mas nao substituir, as
  invariantes de negocio exercitadas pelo caso de uso.
- Campos opcionais vazios so viram null se isso fizer parte do contrato.
- Compare duplicidade com a mesma equivalencia e escopo usados pela regra.
  Verifique diferencas entre a normalizacao Java e as funcoes/collation do banco.
- SELECT antes do INSERT melhora a mensagem, mas nao garante unicidade sob
  concorrencia, mesmo dentro de uma transacao comum.
- Quando a garantia for exigida, alinhe restricao/indice compativel com a regra
  e tratamento do conflito. Nao crie colunas ou restricoes sem autorizacao.
  Se somente a verificacao previa for permitida, documente a limitacao.
- Posicione `@Transactional` na fronteira externa que cobre toda a unidade
  atomica. Uma transacao apenas no repositorio nao une varias chamadas do caso
  de uso. Verifique interceptacao CDI e rollback, inclusive para excecoes checked.
- `flush()` pode antecipar erros SQL e sincronizar o estado quando necessario;
  nao equivale a commit nem deve ser acrescentado indiscriminadamente.
- Use o contrato de erro e os mappers existentes. Diferencie validacao, conflito,
  ausencia e falha tecnica; nao capture Exception para devolver sucesso ou lista
  vazia. Nao exponha SQL ou detalhes internos na resposta.

## 6. Identificadores gerados e chaves compostas

- Quando o banco e o modelo usarem sequence, prefira o mapeamento ORM:
  `@GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "...")`
  associado a `@SequenceGenerator` com nome, sequence e schema corretos.
- Alinhe `allocationSize` ao incremento e a estrategia real da sequence; nao
  copie um valor sem conferir o DDL. Nao gere codigos por MAX(id) + 1.
- Envie o identificador gerado como null antes da persistencia e devolva o
  valor preenchido pelo ORM. Nao tente adivinhar o proximo codigo no caso de uso.
- Sequence nao garante numeracao sem lacunas e normalmente nao reinicia por
  entidade/tenant; essas exigencias precisam de outra decisao de modelagem.
- Em `@IdClass`, use uma classe de identidade com nomes/tipos correspondentes aos
  campos `@Id`, construcao e equals/hashCode adequados ao provedor/versao.
  Nao misture o padrao com `@EmbeddedId` ou adicione `@Embeddable` por analogia.
  Mantenha os mapeamentos dos atributos no local previsto pela estrategia.
- Gerar apenas parte de uma chave composta com `@IdClass` e um recurso do
  Hibernate, nao uma garantia portavel de JPA. Valide o mapeamento na versao real.
- Se a geracao nao ocorrer, inspecione o DDL produzido, a classe da chave e o
  valor inserido antes de substituir o ORM por uma consulta manual.
- Anotacoes nao provisionam a sequence quando a geracao de schema esta
  desabilitada. Prepare migracao/DDL e permissoes pelo processo do ambiente.
  Em base populada, alinhe o proximo valor acima dos dados existentes com cuidado
  operacional e sem concorrencia de gravacoes durante o ajuste.

## 7. Alteracao e exclusao, quando solicitadas

- Localize pela chave completa e pelo escopo autorizado antes de escrever.
- Defina PUT versus PATCH e o significado de campos ausentes/null. Nao
  sobrescreva chave, auditoria ou campos protegidos pelo payload.
- Na verificacao de duplicidade de uma alteracao, exclua o proprio registro
  pela chave completa. Valide referencias e estado de negocio.
- Preserve a estrategia existente de auditoria e controle de concorrencia;
  nao introduza exclusao logica ou versionamento sem requisito.

## 8. Perfis, massa de dados e dependencias

- Isole massa ficticia no perfil dev e em banco local explicitamente descartavel.
  Scripts de teste devem usar outra base; producao nao recebe seed por heranca.
- Quando apropriado ao projeto, desabilite a carga global com
  `quarkus.hibernate-orm.sql-load-script=no-file` e habilite o arquivo em `%dev`.
- Use as propriedades de geracao de schema suportadas pela versao instalada.
  `drop-and-create` destroi dados: nunca o habilite em uma base compartilhada.
- Se o seed insere IDs fixos, alinhe depois a sequence pelo mecanismo do banco,
  somente no ambiente descartavel. Teste uma inclusao apos a carga.
- Nao modifique uma base externa fornecida como fonte sem autorizacao.
- Preserve o BOM do Quarkus. Antes de fixar versoes, confira o gerenciamento de
  dependencias; overrides antigos podem causar falha de linkage no startup.
  Nao atualize dependencias alheias ao trabalho.

## 9. Verificacao e entrega

- Use os runners existentes e execute primeiro os testes focados na mudanca.
- Testes unitarios cobrem regras e coordenacao sem CDI/ORM.
- Testes com `@QuarkusTest`, REST Assured e persistencia verificam a ligacao real
  de rotas, JSON, producers, transacoes, queries e geracao de identificadores.
- Use `@TestProfile`/`QuarkusTestProfile` quando precisar isolar configuracao,
  banco e porta HTTP. Nao limpe tabelas de uma instancia compartilhada.
- Fixtures escritas em outra transacao devem estar confirmadas para a chamada
  HTTP; rollback do teste nao desfaz automaticamente a transacao do endpoint.
  Prepare e limpe dados no banco isolado com o mecanismo existente.
- Com IDs gerados, nao use persist de entidades com IDs arbitrarios para montar
  fixtures. Prefira criacao normal ou SQL controlado no banco de teste, mantendo
  a sequence consistente.
- Cubra apenas os comportamentos tocados: filtros isolados e combinados,
  combinacao sem correspondencia, ausencia de filtros, limites de texto,
  duplicidade normalizada/no escopo, inclusao seguida de consulta e seed seguido
  de inclusao. Inclua autorizacao quando fizer parte da funcionalidade.
- Verifique status, content-type, forma do JSON e valor gerado; mocks nao
  comprovam o funcionamento de uma sequence.
- H2 em modo de compatibilidade nao comprova comportamento do banco de producao.
  Declare essa lacuna e valide SQL/DDL dependente de fornecedor no banco alvo.
- Atualize a documentacao existente com rotas, parametros, exemplos, erros,
  escopo, requisitos operacionais e limitacoes de concorrencia.
- Informe comando executado, codigo de saida, contagens e escopo. Nao declare
  suite completa ou banco real validados quando so houve testes focados/H2.

## Criterios de conclusao

- Apenas as operacoes solicitadas foram implementadas, sem stubs novos.
- Contratos HTTP, chave, escopo e regras de normalizacao estao explicitos.
- Modelos JPA nao vazam para requests, responses ou dominio.
- Estado persistido e identificador gerado chegam corretamente ao consumidor.
- Ausencia, conflitos e falhas tecnicas nao se confundem com sucesso.
- Perfis e fixtures nao atingem dados externos ou ambientes compartilhados.
- Testes pertinentes passaram, ou bloqueios e lacunas foram informados.
