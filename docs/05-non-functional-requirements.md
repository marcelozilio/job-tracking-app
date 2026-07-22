# 05 - Requisitos Não Funcionais

## Segurança

- Autenticação via Spring Security com HTTP Basic.
- Usuários e senhas configurados em `application.yml` via variáveis de ambiente.
- Evolução para OAuth2/OIDC está fora do escopo inicial.
- Credenciais de datasource nunca expostas na API ou em logs.
- Stack traces nunca retornados ao frontend.
- Mensagens de erro amigáveis via `GlobalExceptionHandler`.

```yaml
tracking:
  security:
    users:
      - username: ${APP_USER}
        password: ${APP_PASS}
        roles: USER
```

## Timezone

- Backend configurado em `America/Sao_Paulo`.
- Datas recebidas do frontend são interpretadas neste timezone.
- `startDate` é inclusivo.
- `endDate` é inclusivo para o usuário e convertido para `endDate + 1 dia` internamente nas queries.

## Performance

- Consultas paginadas (padrão: page=0, size=20, máximo: size=100).
- Limite máximo de período consultado configurável por job (`maxPeriodDays`, padrão: 31 dias).
- Queries com timeout configurável por datasource.
- `exitMessage` truncado em 500 caracteres na listagem; mensagem completa apenas no detalhe.
- Steps carregados somente ao detalhar uma execução, nunca na listagem.

## Observabilidade

A API deve gerar logs com:

- Job consultado.
- Período consultado.
- Datasource utilizado.
- Tempo de execução da consulta.
- Erros de conexão.
- Erros de SQL.

Nunca logar credenciais ou dados sensíveis.

## Resiliência

- Se um datasource estiver indisponível, a API retorna erro amigável específico para aquele job.
- Falha em um datasource não impede consulta em outros datasources.
- O endpoint de resumo diário (`/summary`) retorna `datasourceAvailable: false` para jobs com datasource indisponível, sem falhar a resposta completa.
- Health check informa status individual por datasource.

## Manutenibilidade

- Código organizado em camadas (controller, service, repository, dto, model, config, exception, datasource).
- DTOs separados dos objetos de banco.
- Queries centralizadas em repositories.
- Configuração de jobs e datasources desacoplada via `@ConfigurationProperties`.
- Testes unitários para services e mappers.
- Testes de controller com MockMvc.

## Compatibilidade

- Java 17.
- Spring Boot 3.x.
- Spring Batch 5.x (tabelas metadata).
- MySQL.
- Angular 20.

## UX

O frontend deve ser simples e objetivo.

Estados da tela:

- Carregando.
- Sem dados.
- Erro de consulta.
- Datasource indisponível.
- Resultado encontrado.

Status devem ser exibidos com identificação visual clara via Angular Material.

## Regras de status normalizado

| Status Spring Batch | normalizedStatus |
|---------------------|-----------------|
| COMPLETED           | SUCCESS          |
| FAILED              | ERROR            |
| STARTED             | RUNNING          |
| STARTING            | RUNNING          |
| STOPPING            | RUNNING          |
| STOPPED             | STOPPED          |
| ABANDONED           | ABANDONED        |
| UNKNOWN             | UNKNOWN          |
| (sem execução)      | NO_EXECUTION     |

## Detecção de job possivelmente travado

Se uma execução estiver com:

- `STATUS = STARTED`
- `START_TIME` preenchido
- `END_TIME` nulo
- Duração atual maior que `stuckThresholdMinutes` configurado no job (padrão: 60 minutos)

A API marca o campo:

```json
"possibleStuck": true
```

O `stuckThresholdMinutes` é configurável por job no YAML:

```yaml
tracking:
  jobs:
    - key: import-customers
      stuck-threshold-minutes: 120
```

## Configuração de datasources

Cada datasource possui HikariCP independente para garantir isolamento de pool entre bases:

```yaml
tracking:
  datasources:
    customer:
      hikari:
        pool-name: customer-pool
        maximum-pool-size: 5
        connection-timeout: 5000
        query-timeout: 10000
```
