---
name: arquitetura-java-em-camadas
description: "Orienta a implementação de funcionalidades Java com camadas application, domain e infra, inversão de dependência e separação entre contratos HTTP, negócio e persistência. Use ao criar endpoints, casos de uso, repositórios ou adaptadores seguindo Clean Architecture ou Arquitetura Hexagonal, ou ao organizar responsabilidades entre essas camadas. Não é uma migração automática nem um inventário de um projeto específico."
---

# Arquitetura Java em camadas

## Objetivo

Implementar funcionalidades com regras de negócio independentes de transporte e
persistência. A organização é inspirada em Clean Architecture e Arquitetura
Hexagonal; não exige reproduzir todas as abstrações desses estilos.

Esta skill define responsabilidades e direção de dependências. Não incorpora
nomes de entidades, regras de negócio, tabelas ou configurações de um projeto
específico.

## Antes de implementar

1. Leia as instruções do repositório, o manifesto de dependências e um fluxo
   existente de ponta a ponta.
2. Identifique as convenções de pacotes, injeção, mapeamento, validação,
   transações, erros e testes.
3. Separe padrões funcionais de código incompleto, acoplamentos acidentais e
   defeitos. Não replique stubs ou falhas silenciosas como convenção.
4. Preserve contratos e comportamentos existentes, salvo mudança solicitada.
5. Reutilize a estrutura e as ferramentas instaladas. Não renomeie pacotes,
   troque frameworks ou reorganize o projeto apenas para seguir este exemplo.

## Estrutura de referência

Os caminhos abaixo são uma proposta para projetos novos, não uma exigência de
renomeação em projetos existentes. Podem ser repetidos por módulo funcional.

```text
<pacote-base>/
├── application/
│   ├── controller/
│   │   ├── request/
│   │   ├── response/
│   │   └── mapper/
│   ├── producer/
│   └── error/
├── domain/
│   ├── entity/
│   ├── usecase/
│   │   ├── impl/
│   │   ├── input/
│   │   └── output/
│   ├── repository/
│   └── exception/
└── infra/
    ├── repository/
    ├── persistence/
    │   ├── entity/
    │   ├── id/
    │   ├── mapper/
    │   └── converter/
    └── provider/
        └── exception/
```

Crie apenas os pacotes e tipos necessários à funcionalidade.

## Responsabilidades e dependências

```text
application ──→ domain ←── infra
```

### Application: adaptar a entrada e a saída

- Controllers recebem requisições, obtêm a identidade autenticada, validam o
  contrato de entrada, chamam casos de uso e constroem respostas HTTP.
- Requests e responses representam o contrato público da API.
- Mappers convertem contratos de transporte em entradas de negócio e resultados
  de negócio em respostas.
- Producers ou configurações de composição conectam interfaces a implementações.
- Não execute SQL, exponha entidades JPA ou implemente regras de negócio no
  controller.
- Não confie em campos enviados pelo cliente para definir identidade de auditoria
  quando a operação exige a identidade autenticada.

### Domain: executar o negócio

- Entidades e objetos de valor representam conceitos, estado e invariantes.
- Casos de uso coordenam uma operação, validam regras e acionam contratos de
  persistência ou integração.
- Interfaces de repositórios e demais portas de saída expressam necessidades do
  negócio, sem tipos de HTTP, ORM ou SDKs externos.
- Inputs e outputs representam dados da operação; não são, por si só, portas de
  integração. Uma porta é um contrato de comportamento.
- Receba dependências pelo construtor. Mantenha regras testáveis sem servidor,
  banco ou contêiner de injeção.
- Não importe application ou infra. Não introduza dependências de REST, CDI, JPA
  ou detalhes do banco no domínio.

### Infra: implementar os detalhes técnicos

- Repositórios concretos implementam os contratos definidos pelo domínio.
- Entidades de persistência descrevem tabelas, colunas e relacionamentos.
- Identificadores compostos e conversores pertencem à persistência.
- Mappers convertem entidades persistidas em modelos de domínio e vice-versa.
- Adaptadores de serviços externos isolam clientes, protocolos e tipos técnicos.
- Tradutores de exceção adaptam falhas ao transporte na fronteira externa.
  Siga a localização e o registro exigidos pelo framework do projeto.
- Não decida regras de negócio nessa camada.

### Composição

O ponto de composição pode conhecer interfaces e implementações para conectá-las.
Em CDI, producers podem construir casos de uso com repositórios injetados. Use o
mecanismo equivalente já adotado em outros frameworks.

Essa exceção de montagem não autoriza controllers ou regras de negócio a depender
de implementações concretas da infraestrutura.

## Fluxo e modelos

```text
Request → mapper da aplicação → input do caso de uso
        → regras e modelos de domínio → interface de repositório
        → implementação de infraestrutura → mapper de persistência → banco

Resultado de domínio / output → mapper da aplicação → response HTTP
```

- Não reutilize entidades JPA como request, response ou contrato do caso de uso.
- Não obrigue respostas HTTP a conhecer schemas de persistência.
- Use records para dados imutáveis quando adequados e compatíveis com o projeto.
- Use interfaces para fronteiras que precisem de contrato; não crie uma interface
  para cada classe por obrigação.
- Não crie DTOs, mappers ou camadas sem uma separação de responsabilidade real.
- Use o padrão de mapeamento existente, manual ou gerado. Não adicione uma
  biblioteca apenas para realizar uma conversão simples.

## Validação, transações e erros

- Valide formato e requisitos do contrato na entrada da aplicação.
- Garanta invariantes e regras de negócio no domínio, mesmo quando houver
  validação HTTP. Não dependa do controller como única proteção.
- Reutilize validadores apropriados e trate seus resultados; chamar um predicado
  e ignorar o retorno não rejeita dados inválidos.
- Defina a fronteira transacional conforme a atomicidade da operação. Uma
  operação com várias escritas não deve confirmar alterações parciais.
- Configure transações na camada externa apropriada e observe interceptação,
  rollback e propagação do framework. Não introduza anotações técnicas no domínio
  apenas para obter uma transação.
- Verificações prévias de duplicidade não substituem garantias de unicidade e
  tratamento de concorrência na persistência quando necessários.
- Diferencie ausência esperada de registro, violação de negócio e falha técnica.
  Preserve a convenção do contrato existente para representar ausência.
- Traduza erros nas fronteiras, preserve causas técnicas e evite expor detalhes
  internos ao consumidor.
- Registre tradutores de exceção conforme o framework e verifique os códigos
  HTTP do contrato; não transforme toda falha em uma resposta genérica.
- Nunca use capturas vazias, descarte erros ou retorne sucesso sem executar a
  operação.

## Roteiro para uma funcionalidade

1. Confirme comportamento, entradas, saídas, erros, autorização e efeitos.
2. Identifique os modelos de domínio necessários e suas invariantes.
3. Defina o caso de uso e seus contratos de entrada e saída, quando necessários.
4. Declare ou reutilize as interfaces de dependência exigidas pela operação.
5. Implemente as regras e a coordenação no caso de uso.
6. Implemente os adaptadores, consultas e mapeamentos técnicos.
7. Conecte as dependências no ponto de composição.
8. Adapte a operação ao transporte no controller.
9. Verifique validação, auditoria, transação e tradução de erros.
10. Valide o comportamento com testes focados e a compilação existente.

## Verificação

- Domínio: teste regras, limites, duplicidades e efeitos com dependências
  substituíveis, sem infraestrutura real.
- Aplicação: teste adaptação de dados, identidade, rejeição de entradas e
  respostas conforme o contrato.
- Infraestrutura: teste consultas, mapeamentos e propagação ou tradução de falhas.
  Use integração quando mocks não comprovarem o comportamento necessário.
- Quando alterar composição ou interceptadores, verifique a ligação real no
  framework; um teste isolado com mocks não comprova CDI, segurança ou transação.
- Execute os comandos existentes mais específicos para a mudança. Informe o que
  foi executado e qualquer limitação, sem declarar validação que não ocorreu.

## Critérios de conclusão

- A funcionalidade atende ao comportamento solicitado sem mudanças alheias.
- O domínio não depende das camadas externas.
- O controller não acessa diretamente a persistência.
- Modelos técnicos não vazam pelos contratos de negócio ou da API.
- Dependências, transações e tradutores estão conectados quando necessários.
- Não há stubs executáveis, falhas silenciosas ou sucesso aparente.
- Os testes pertinentes e a compilação foram verificados, ou o impedimento foi
  explicitamente informado.
