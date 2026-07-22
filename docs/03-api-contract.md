# 03 - Contrato da API

## Base path

```http
/api/tracking
```

## Convenções de data

- Formato de entrada: `yyyy-MM-dd` (ex: `2026-06-01`).
- Timezone interpretado como `America/Sao_Paulo`.
- `startDate` é inclusivo.
- `endDate` é inclusivo para o cliente; internamente convertido para `endDate + 1 dia` na query.

## 1. Listar jobs disponíveis

```http
GET /api/tracking/jobs
```

### Resposta

```json
[
  {
    "key": "import-customers",
    "jobName": "importCustomersJob",
    "displayName": "Importação de Clientes",
    "description": "Job responsável por importar clientes",
    "enabled": true
  }
]
```

## 2. Listar execuções de um job

```http
GET /api/tracking/jobs/{jobKey}/executions?startDate=2026-06-01&endDate=2026-06-01&page=0&size=20
```

### Parâmetros

| Campo     | Obrigatório | Descrição                                    |
|-----------|------------:|----------------------------------------------|
| jobKey    | Sim         | Chave interna do job configurado              |
| startDate | Sim         | Data inicial do filtro (inclusivo)            |
| endDate   | Sim         | Data final do filtro (inclusivo)              |
| page      | Não         | Página da consulta (padrão: 0)               |
| size      | Não         | Tamanho da página (padrão: 20, máximo: 100)  |

### Resposta

```json
{
  "content": [
    {
      "jobExecutionId": 123,
      "jobInstanceId": 456,
      "jobName": "importCustomersJob",
      "displayName": "Importação de Clientes",
      "status": "FAILED",
      "normalizedStatus": "ERROR",
      "exitCode": "FAILED",
      "exitMessage": "Erro ao processar arquivo...",
      "createTime": "2026-06-01T10:00:00",
      "startTime": "2026-06-01T10:00:01",
      "endTime": "2026-06-01T10:05:00",
      "durationSeconds": 299,
      "lastUpdated": "2026-06-01T10:05:00",
      "possibleStuck": false
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 1
}
```

Observações:
- `exitMessage` é truncado em 500 caracteres na listagem. O detalhe retorna a mensagem completa.
- `durationSeconds` é calculado como `NOW() - startTime` quando `endTime` for nulo (job em execução).
- `possibleStuck` é `true` quando `status = STARTED`, `endTime` nulo e duração maior que `stuckThresholdMinutes` configurado no job.

## 3. Detalhar execução

```http
GET /api/tracking/jobs/{jobKey}/executions/{jobExecutionId}
```

### Resposta

```json
{
  "jobExecutionId": 123,
  "jobInstanceId": 456,
  "jobName": "importCustomersJob",
  "displayName": "Importação de Clientes",
  "status": "FAILED",
  "normalizedStatus": "ERROR",
  "exitCode": "FAILED",
  "exitMessage": "Erro ao processar arquivo — mensagem completa aqui",
  "createTime": "2026-06-01T10:00:00",
  "startTime": "2026-06-01T10:00:01",
  "endTime": "2026-06-01T10:05:00",
  "durationSeconds": 299,
  "lastUpdated": "2026-06-01T10:05:00",
  "possibleStuck": false,
  "steps": [
    {
      "stepExecutionId": 999,
      "stepName": "readFileStep",
      "status": "COMPLETED",
      "normalizedStatus": "SUCCESS",
      "exitCode": "COMPLETED",
      "exitMessage": "",
      "readCount": 1000,
      "writeCount": 1000,
      "commitCount": 10,
      "rollbackCount": 0,
      "readSkipCount": 0,
      "processSkipCount": 0,
      "writeSkipCount": 0,
      "filterCount": 0,
      "startTime": "2026-06-01T10:00:01",
      "endTime": "2026-06-01T10:03:00",
      "durationSeconds": 179
    }
  ]
}
```

## 4. Listar steps de uma execução

```http
GET /api/tracking/jobs/{jobKey}/executions/{jobExecutionId}/steps
```

### Resposta

```json
[
  {
    "stepExecutionId": 999,
    "stepName": "readFileStep",
    "status": "COMPLETED",
    "normalizedStatus": "SUCCESS",
    "exitCode": "COMPLETED",
    "exitMessage": "",
    "readCount": 1000,
    "writeCount": 1000,
    "commitCount": 10,
    "rollbackCount": 0,
    "readSkipCount": 0,
    "processSkipCount": 0,
    "writeSkipCount": 0,
    "filterCount": 0,
    "startTime": "2026-06-01T10:00:01",
    "endTime": "2026-06-01T10:03:00",
    "durationSeconds": 179
  }
]
```

## 5. Resumo diário (daily board)

```http
GET /api/tracking/summary?date=2026-06-01&jobs=import-customers,process-invoices
```

### Parâmetros

| Campo | Obrigatório | Descrição                                                  |
|-------|------------:|------------------------------------------------------------|
| date  | Sim         | Data do resumo (yyyy-MM-dd)                                |
| jobs  | Não         | Lista de jobKeys separados por vírgula. Padrão: todos ativos |

### Resposta

```json
[
  {
    "jobKey": "import-customers",
    "displayName": "Importação de Clientes",
    "lastExecutionId": 123,
    "status": "FAILED",
    "normalizedStatus": "ERROR",
    "startTime": "2026-06-01T10:00:01",
    "endTime": "2026-06-01T10:05:00",
    "durationSeconds": 299,
    "possibleStuck": false,
    "datasourceAvailable": true,
    "executionCount": 3
  },
  {
    "jobKey": "process-invoices",
    "displayName": "Processamento de Faturas",
    "lastExecutionId": null,
    "status": null,
    "normalizedStatus": "NO_EXECUTION",
    "startTime": null,
    "endTime": null,
    "durationSeconds": null,
    "possibleStuck": false,
    "datasourceAvailable": true,
    "executionCount": 0
  }
]
```

Observações:
- Retorna a última execução de cada job no dia informado.
- Se o datasource estiver indisponível, `datasourceAvailable` é `false` e os demais campos de execução são nulos.
- `executionCount` informa quantas execuções ocorreram no dia para aquele job.

## 6. Health dos datasources

```http
GET /api/tracking/health/datasources
```

### Resposta

```json
[
  {
    "datasourceKey": "customer",
    "status": "UP"
  },
  {
    "datasourceKey": "invoice",
    "status": "DOWN",
    "error": "Connection timeout"
  }
]
```

## Tabela de status normalizados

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

## Erros da API

```json
{
  "timestamp": "2026-06-01T10:00:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Período máximo permitido é de 31 dias para este job",
  "path": "/api/tracking/jobs/import-customers/executions"
}
```

Stack traces nunca são retornados ao cliente.
