# 09 - Backend

## Visão geral

API REST somente-leitura que expõe dados de execuções de jobs Spring Batch, consultando diretamente as tabelas de metadata geradas pelo framework (`BATCH_JOB_INSTANCE`, `BATCH_JOB_EXECUTION`, `BATCH_STEP_EXECUTION`).

A aplicação não controla nem modifica jobs. Ela apenas lê e apresenta os dados que o Spring Batch já persiste.

---

## Stack

| Tecnologia | Versão | Papel |
|---|---|---|
| Java | 17 | Linguagem |
| Spring Boot | 3.3 | Framework principal |
| Spring MVC | 6.x | Camada HTTP |
| Spring Security | 6.x | Autenticação HTTP Basic |
| Spring Actuator | 3.3 | Health check e métricas |
| NamedParameterJdbcTemplate | 6.x | Acesso ao banco (sem JPA/ORM) |
| HikariCP | 5.x | Pool de conexões |
| MySQL Connector/J | 8.x | Driver JDBC |
| Maven | 3.8+ | Build e gestão de dependências |

---

## Arquitetura em camadas

```
HTTP Request
     │
     ▼
┌─────────────────────────────────────────────────────────────┐
│  config/RequestLoggingFilter  (MDC + log de acesso)         │
│  Spring Security Filter Chain (HTTP Basic)                  │
└─────────────────────────────────────────────────────────────┘
     │
     ▼
┌─────────────────────────────────────────────────────────────┐
│  Controller Layer                                           │
│  JobController · ExecutionController                        │
│  SummaryController · HealthController                       │
└─────────────────────────────────────────────────────────────┘
     │
     ▼
┌─────────────────────────────────────────────────────────────┐
│  Service Layer                                              │
│  JobService · TrackingService · SummaryService              │
│  HealthService · StatusMapper                               │
└─────────────────────────────────────────────────────────────┘
     │
     ▼
┌─────────────────────────────────────────────────────────────┐
│  Repository Layer                                           │
│  JobExecutionRepository · StepExecutionRepository          │
│  (NamedParameterJdbcTemplate — SQL puro)                    │
└─────────────────────────────────────────────────────────────┘
     │
     ▼
┌─────────────────────────────────────────────────────────────┐
│  DataSourceRegistry                                         │
│  (resolve datasource por chave de job)                      │
└─────────────────────────────────────────────────────────────┘
     │
     ▼
  MySQL 1 ... MySQL N  (um banco por sistema que roda Spring Batch)
```

### Por que não JPA?

As tabelas do Spring Batch são criadas e gerenciadas pelo próprio framework. Mapear essas tabelas via JPA criaria entidades que nunca são necessárias na camada de negócio e complicaria a configuração com múltiplos datasources. O `NamedParameterJdbcTemplate` é mais direto e suficiente para consultas de leitura.

---

## Estrutura de packages

```
com.example.tracking
├── config/
│   ├── DataSourceConfig.java          # Cria HikariDataSource + JdbcTemplate por datasource
│   ├── RequestLoggingFilter.java      # Loga requests com MDC (requestId, user, duração)
│   ├── SecurityConfig.java            # HTTP Basic + headers de segurança
│   ├── TrackedJobsProperties.java     # Binding de application.yml → @ConfigurationProperties
│   └── WebConfig.java                 # CORS por lista de origens permitidas
│
├── controller/
│   ├── ExecutionController.java       # /api/tracking/jobs/{key}/executions
│   ├── HealthController.java          # /api/tracking/health/datasources
│   ├── JobController.java             # /api/tracking/jobs
│   └── SummaryController.java         # /api/tracking/summary
│
├── datasource/
│   └── DataSourceRegistry.java        # Map<String, NamedParameterJdbcTemplate>
│
├── dto/
│   ├── request/
│   │   ├── ExecutionFilterRequest.java
│   │   └── SummaryRequest.java
│   └── response/
│       ├── ApiErrorDto.java
│       ├── DatasourceHealthDto.java
│       ├── ExecutionDetailDto.java
│       ├── JobDto.java
│       ├── JobExecutionDto.java
│       ├── JobSummaryDto.java
│       ├── PagedResponse.java
│       └── StepExecutionDto.java
│
├── exception/
│   ├── DatasourceUnavailableException.java
│   ├── GlobalExceptionHandler.java    # @RestControllerAdvice com handlers por tipo
│   ├── InvalidDateRangeException.java
│   ├── JobNotFoundException.java
│   └── TrackingQueryException.java
│
├── model/
│   ├── NormalizedStatus.java          # Enum: SUCCESS, ERROR, RUNNING, STOPPED, ABANDONED, UNKNOWN, NO_EXECUTION
│   └── TrackedJob.java                # Record imutável com configuração de um job
│
├── repository/
│   ├── JobExecutionRepository.java    # Queries em BATCH_JOB_EXECUTION + JOB_INSTANCE
│   └── StepExecutionRepository.java   # Queries em BATCH_STEP_EXECUTION
│
└── service/
    ├── HealthService.java             # Ping em cada datasource
    ├── JobService.java                # Lista e resolve jobs configurados
    ├── StatusMapper.java              # Normaliza status Batch → NormalizedStatus
    ├── SummaryService.java            # Resumo diário por job
    └── TrackingService.java           # Listagem paginada, detalhe e steps
```

---

## Infraestrutura de banco de dados

### Múltiplos datasources

Cada job configurado aponta para um `datasource-key`. O `DataSourceConfig` lê a seção `tracking.datasources` do YAML e cria um `HikariDataSource` independente por entrada:

```
application.yml
└── tracking.datasources
    ├── customer → HikariDataSource → NamedParameterJdbcTemplate
    └── invoice  → HikariDataSource → NamedParameterJdbcTemplate
```

O `DataSourceRegistry` é um mapa em memória que o `TrackingService` usa para obter o template correto pelo `datasource-key` do job.

### Configuração do pool por datasource

```yaml
tracking:
  datasources:
    customer:
      url: jdbc:mysql://...
      username: ...
      password: ...
      hikari:
        maximum-pool-size: 5
        minimum-idle: 1
        connection-timeout: 5000      # ms — falha rápido se banco indisponível
        idle-timeout: 300000          # ms
        max-lifetime: 600000          # ms
        query-timeout-seconds: 10     # timeout por query
```

### Timezone

O backend usa `America/Sao_Paulo` como timezone padrão via Jackson e `serverTimezone` na URL JDBC. O MySQL deve ser configurado com `TZ: America/Sao_Paulo` para que `NOW()` e as colunas `DATETIME` sejam consistentes com o Java.

---

## Segurança

### Autenticação

HTTP Basic com usuários em memória definidos no `application.yml`. Sem sessão (stateless). Credenciais são lidas via variáveis de ambiente:

```yaml
tracking:
  security:
    users:
      - username: ${APP_USER:admin}
        password: ${APP_PASS:admin}
        roles: USER
```

### Headers HTTP

Configurados no `SecurityConfig`:

| Header | Valor |
|---|---|
| `X-Content-Type-Options` | `nosniff` |
| `X-Frame-Options` | `DENY` |
| `Strict-Transport-Security` | `max-age=31536000; includeSubDomains` |
| `Referrer-Policy` | `strict-origin-when-cross-origin` |
| `X-Request-Id` | UUID gerado por request (via MDC) |

### CORS

Lista de origens permitidas configurável:

```yaml
tracking:
  cors:
    allowed-origins:
      - ${CORS_ALLOWED_ORIGIN:http://localhost:4200}
```

---

## Logs

Formato:
```
2026-06-08 20:41:06 [http-nio-8080-exec-1] [a1b2c3d4] INFO  c.e.t.c.RequestLoggingFilter - GET /api/tracking/jobs 200 45ms user=admin
```

O campo `[a1b2c3d4]` é o `requestId` injetado no MDC. Cada request gera um UUID curto que permite correlacionar todas as linhas de log de uma mesma chamada.

Nível de log configurável via variável de ambiente `LOG_LEVEL` (padrão: `INFO`).

---

## Normalização de status

O Spring Batch usa status como `COMPLETED`, `FAILED`, `STARTED`, etc. O `StatusMapper` normaliza para `NormalizedStatus`:

| Spring Batch | NormalizedStatus |
|---|---|
| `COMPLETED` | `SUCCESS` |
| `FAILED` | `ERROR` |
| `STARTED`, `STARTING`, `STOPPING` | `RUNNING` |
| `STOPPED` | `STOPPED` |
| `ABANDONED` | `ABANDONED` |
| sem execução | `NO_EXECUTION` |
| outro | `UNKNOWN` |

O `possibleStuck` é `true` quando o status é `STARTED` e o job está rodando há mais tempo que `stuckThresholdMinutes` (configurável por job, padrão 60 minutos).

---

## Endpoints

| Método | Path | Descrição |
|---|---|---|
| GET | `/api/tracking/jobs` | Lista jobs ativos, ordenados por nome |
| GET | `/api/tracking/jobs/{jobKey}/executions` | Execuções paginadas por período (`startDate`, `endDate`, `page`, `size`) |
| GET | `/api/tracking/jobs/{jobKey}/executions/{id}` | Detalhe de uma execução com steps embutidos |
| GET | `/api/tracking/jobs/{jobKey}/executions/{id}/steps` | Lista de steps da execução |
| GET | `/api/tracking/summary` | Resumo diário (`date`, `jobs` opcional) |
| GET | `/api/tracking/health/datasources` | Status de cada datasource |
| GET | `/actuator/health` | Health geral (público) |
| GET | `/actuator/info` | Info da aplicação (público) |

Todos requerem HTTP Basic, exceto os dois últimos.

---

## Adicionando um novo job

1. Adicione o datasource (se ainda não existir):
```yaml
tracking:
  datasources:
    novo-sistema:
      url: jdbc:mysql://host:3306/novo_sistema?serverTimezone=America/Sao_Paulo
      username: usuario
      password: senha
```

2. Configure o job:
```yaml
tracking:
  jobs:
    - key: meu-job              # identificador único na API
      job-name: meuJobBean      # nome do @Bean do Job no Spring Batch
      display-name: Meu Job     # nome exibido no frontend
      datasource-key: novo-sistema
      table-prefix: BATCH_      # prefixo das tabelas (padrão do Spring Batch)
      stuck-threshold-minutes: 60
      max-period-days: 31
      enabled: true
```

Não é necessário nenhuma alteração no código Java.
