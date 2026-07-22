# 02 - Arquitetura

## Visão geral

A solução será composta por duas aplicações principais:

- Backend: API REST em Spring Boot com Java 17.
- Frontend: aplicação Angular 20 para consulta e visualização.

Arquitetura conceitual:

```text
Frontend Angular 20
        |
        v
Backend Spring Boot Java 17
        |
        +-- Datasource Job A - MySQL (HikariCP próprio)
        |
        +-- Datasource Job B - MySQL (HikariCP próprio)
        |
        +-- Datasource Job C - MySQL (HikariCP próprio)
```

## Backend

O backend deve ser responsável por:

- Expor endpoints REST.
- Autenticar requisições via HTTP Basic.
- Validar filtros recebidos.
- Identificar o datasource correto com base no job selecionado.
- Executar queries nas tabelas metadata Spring Batch.
- Transformar os dados técnicos em DTOs amigáveis para o frontend.
- Padronizar status e mensagens.
- Tratar erros sem expor stack traces.
- Registrar logs de consulta.

## Frontend

O frontend deve ser responsável por:

- Exibir tela de filtros (job + período).
- Listar jobs disponíveis.
- Permitir seleção de período.
- Exibir tabela de execuções com status colorido.
- Exibir detalhe da execução com steps.
- Exibir tela de resumo diário (daily board): status da última execução de cada job selecionado no dia — foco em sucesso/erro sem detalhes. Parte da rotina diária do time.
- Usar cores para status (Angular Material).
- Tratar estados de tela: carregando, sem dados, erro, datasource indisponível.

## Tecnologias do Frontend

- Angular 20.
- Standalone Components (sem NgModule).
- Angular Material para UI.
- Signals para gerenciamento de estado local.
- Sem NgRx.

## Organização sugerida do backend

```text
backend/
└── src/main/java/com/example/tracking
    ├── TrackingApplication.java
    ├── config/
    ├── controller/
    ├── datasource/
    ├── dto/
    ├── exception/
    ├── model/
    ├── repository/
    └── service/
```

## Camadas

### Controller

Recebe requisições HTTP, valida parâmetros simples e delega para service.

### Service

Contém a regra de negócio da aplicação de tracking.

Responsabilidades:

- Validar job informado.
- Validar período (respeitar maxPeriodDays por job).
- Resolver datasource.
- Orquestrar chamadas aos repositories.
- Montar respostas completas.

### Repository

Executa queries SQL nativas usando `JdbcTemplate` ou `NamedParameterJdbcTemplate`.

Não deve conter regra de negócio.

Suporta tablePrefix configurável por job para compor os nomes das tabelas Spring Batch dinamicamente.

### Datasource

Camada responsável por manter o registro de múltiplos datasources como beans Spring dedicados.

### Model

Objetos de domínio interno: `TrackedJob`, `TrackedDatasource`, `NormalizedStatus`.

### DTO

Objetos de entrada e saída da API.

Não retornar diretamente estruturas internas do banco.

## Configuração de jobs

```yaml
tracking:
  jobs:
    - key: import-customers
      job-name: importCustomersJob
      display-name: Importação de Clientes
      description: Job responsável por importar clientes do sistema legado
      datasource-key: customer
      table-prefix: BATCH_
      stuck-threshold-minutes: 60
      max-period-days: 31
      enabled: true
```

## Configuração de datasources

```yaml
tracking:
  datasources:
    customer:
      url: jdbc:mysql://localhost:3306/customer_batch
      username: ${CUSTOMER_DB_USER}
      password: ${CUSTOMER_DB_PASS}
      hikari:
        pool-name: customer-pool
        maximum-pool-size: 5
        connection-timeout: 5000
        query-timeout: 10000
    invoice:
      url: jdbc:mysql://localhost:3306/invoice_batch
      username: ${INVOICE_DB_USER}
      password: ${INVOICE_DB_PASS}
      hikari:
        pool-name: invoice-pool
        maximum-pool-size: 5
        connection-timeout: 5000
        query-timeout: 10000
```

Credenciais obrigatoriamente via variáveis de ambiente. Nunca hardcoded em YAML versionado.

## Configuração de segurança

```yaml
tracking:
  security:
    users:
      - username: ${APP_USER}
        password: ${APP_PASS}
        roles: USER
```

Mecanismo: Spring Security com HTTP Basic.
Evolução futura para OAuth2/OIDC está fora do escopo inicial.

## Timezone

- Backend configurado em `America/Sao_Paulo`.
- Datas enviadas pelo frontend são interpretadas neste timezone.
- `startDate` é inclusivo.
- `endDate` é inclusivo para o usuário e convertido internamente para `endDate + 1 dia` na query (filtro `CREATE_TIME < endDate+1`).

## Estratégia de múltiplos datasources

Cada datasource configurado no YAML resulta em um `@Bean` dedicado de `DataSource` e `JdbcTemplate`, criados programaticamente na inicialização da aplicação via `DataSourceConfig`.

Vantagens desta abordagem:

- Visibilidade clara de cada datasource no contexto Spring.
- HikariCP totalmente independente por datasource (pool, timeout, métricas).
- Facilita troubleshooting e observabilidade.
- Sem risco de vazamento de contexto entre threads (descarta necessidade de `AbstractRoutingDataSource`).

Cada `JdbcTemplate` é registrado no `DataSourceRegistry` sob a chave do datasource correspondente, permitindo resolução em tempo de execução pelo `key` do job.

## Decisão arquitetural importante

Usar `JdbcTemplate` em vez de JPA.

Motivos:

- As tabelas Spring Batch são tabelas técnicas.
- A aplicação é somente leitura.
- Queries nativas são mais simples e previsíveis.
- Evita mapear entidades desnecessárias.
- Facilita consultar bases diferentes com prefixos diferentes.
