# 07 - Plano de Implementação

## Fase 1 - Estrutura inicial

Criar estrutura do projeto:

- Backend Spring Boot 3.x com Java 17.
- Frontend Angular.
- Pasta docs.
- README.
- CLAUDE.md.

## Fase 2 - Backend base

Criar packages:

```text
config
controller
datasource
dto
exception
repository
service
```

Criar aplicação Spring Boot inicial.

Criar configuração base do Maven.

## Fase 3 - Configuração de jobs

Criar modelo para jobs rastreados:

- key
- jobName
- displayName
- description
- datasourceKey
- enabled

Criar endpoint:

```http
GET /api/tracking/jobs
```

## Fase 4 - Múltiplos datasources

Criar estratégia para resolver datasource por chave.

Criar configuração em `application.yml`.

Criar health check simples por datasource.

## Fase 5 - Consulta de execuções

Criar repository com query para listar execuções por job e período.

Criar paginação.

Criar endpoint:

```http
GET /api/tracking/jobs/{jobKey}/executions
```

## Fase 6 - Detalhe da execução

Criar query para buscar dados da execução.

Criar query para buscar steps.

Criar endpoint:

```http
GET /api/tracking/jobs/{jobKey}/executions/{jobExecutionId}
```

## Fase 7 - Normalização de status

Criar enum ou mapper para converter status Spring Batch para status amigável.

Exemplo:

- COMPLETED -> SUCCESS
- FAILED -> ERROR
- STARTED -> RUNNING

## Fase 8 - Tratamento de erros

Criar exceptions específicas:

- JobNotFoundException
- DatasourceNotFoundException
- TrackingQueryException
- InvalidDateRangeException

Criar handler global com `@ControllerAdvice`.

## Fase 9 - Frontend Angular

Criar telas:

- Filtro por job e data.
- Tabela de execuções.
- Detalhe da execução.
- Lista/timeline de steps.

## Fase 10 - Testes

Criar testes unitários para:

- Service de jobs.
- Service de tracking.
- Mapper de status.
- Validação de período.

Criar testes de controller com MockMvc.

## Fase 11 - Ajustes finais

Adicionar:

- Logs.
- Timeouts.
- Validação de período máximo.
- Documentação de execução local.
- Exemplos de configuração.
