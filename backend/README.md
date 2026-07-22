# Backend — Spring Batch Tracker API

API REST para consulta de execuções Spring Batch, lendo diretamente as tabelas metadata geradas pelo framework.

## Stack

- Java 17
- Spring Boot 3.3
- Spring Security (HTTP Basic)
- Spring Actuator
- NamedParameterJdbcTemplate (sem JPA)
- HikariCP por datasource
- MySQL Connector/J 8

## Execução

```bash
# Subir bancos antes
docker compose up -d

# Iniciar a API
mvn spring-boot:run
```

A API sobe em `http://localhost:8080`.

Para usar o profile local (sobrescreve credenciais):

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

## Estrutura de packages

```
com.example.tracking
├── config/         SecurityConfig, WebConfig, DataSourceConfig, RequestLoggingFilter
├── controller/     JobController, ExecutionController, SummaryController, HealthController
├── datasource/     DataSourceRegistry
├── dto/
│   ├── request/    ExecutionFilterRequest, SummaryRequest
│   └── response/   JobDto, JobExecutionDto, ExecutionDetailDto, StepExecutionDto,
│                   JobSummaryDto, DatasourceHealthDto, PagedResponse, ApiErrorDto
├── exception/      GlobalExceptionHandler + exceptions específicas
├── model/          TrackedJob, NormalizedStatus
├── repository/     JobExecutionRepository, StepExecutionRepository
└── service/        JobService, TrackingService, SummaryService, HealthService, StatusMapper
```

## Testes

```bash
# Unitários e de controller (sem banco)
mvn test

# Funcionais de API (sobem MySQL via Testcontainers)
mvn test -Pfunctional
```

## Adicionando um datasource

1. Adicione em `application.yml`:

```yaml
tracking:
  datasources:
    novo-ds:
      url: jdbc:mysql://host:3306/banco?serverTimezone=America/Sao_Paulo
      username: usuario
      password: senha
```

2. Referencie o datasource em um job:

```yaml
tracking:
  jobs:
    - key: meu-job
      datasource-key: novo-ds
```

O `DataSourceConfig` cria automaticamente um pool HikariCP por entrada em `tracking.datasources`.

## Logs

Logs incluem `requestId` via MDC para correlação de requisições:

```
2026-06-03 22:00:00 [http-nio-8080-exec-1] [a1b2c3d4] INFO  c.e.t.c.RequestLoggingFilter - GET /api/tracking/jobs 200 45ms user=admin
```

Para aumentar o nível de log:

```bash
LOG_LEVEL=DEBUG mvn spring-boot:run
```
