# 04 - Banco de Dados

## Fonte dos dados

A aplicação deve consultar as tabelas metadata do Spring Batch.

Principais tabelas:

- `BATCH_JOB_INSTANCE`
- `BATCH_JOB_EXECUTION`
- `BATCH_JOB_EXECUTION_PARAMS`
- `BATCH_STEP_EXECUTION`
- `BATCH_JOB_EXECUTION_CONTEXT`
- `BATCH_STEP_EXECUTION_CONTEXT`

## Consulta de execuções do job

```sql
SELECT
    ji.JOB_INSTANCE_ID,
    ji.JOB_NAME,
    je.JOB_EXECUTION_ID,
    je.STATUS AS JOB_STATUS,
    je.EXIT_CODE AS JOB_EXIT_CODE,
    je.EXIT_MESSAGE AS JOB_EXIT_MESSAGE,
    je.CREATE_TIME,
    je.START_TIME,
    je.END_TIME,
    TIMESTAMPDIFF(SECOND, je.START_TIME, je.END_TIME) AS DURATION_SECONDS,
    je.LAST_UPDATED
FROM BATCH_JOB_INSTANCE ji
JOIN BATCH_JOB_EXECUTION je
    ON je.JOB_INSTANCE_ID = ji.JOB_INSTANCE_ID
WHERE ji.JOB_NAME = :jobName
  AND je.CREATE_TIME >= :startDate
  AND je.CREATE_TIME < :endDate
ORDER BY je.CREATE_TIME DESC
LIMIT :limit OFFSET :offset;
```

## Count para paginação

```sql
SELECT COUNT(1)
FROM BATCH_JOB_INSTANCE ji
JOIN BATCH_JOB_EXECUTION je
    ON je.JOB_INSTANCE_ID = ji.JOB_INSTANCE_ID
WHERE ji.JOB_NAME = :jobName
  AND je.CREATE_TIME >= :startDate
  AND je.CREATE_TIME < :endDate;
```

## Consulta de detalhe da execução

```sql
SELECT
    ji.JOB_INSTANCE_ID,
    ji.JOB_NAME,
    je.JOB_EXECUTION_ID,
    je.STATUS AS JOB_STATUS,
    je.EXIT_CODE AS JOB_EXIT_CODE,
    je.EXIT_MESSAGE AS JOB_EXIT_MESSAGE,
    je.CREATE_TIME,
    je.START_TIME,
    je.END_TIME,
    TIMESTAMPDIFF(SECOND, je.START_TIME, je.END_TIME) AS DURATION_SECONDS,
    je.LAST_UPDATED
FROM BATCH_JOB_INSTANCE ji
JOIN BATCH_JOB_EXECUTION je
    ON je.JOB_INSTANCE_ID = ji.JOB_INSTANCE_ID
WHERE ji.JOB_NAME = :jobName
  AND je.JOB_EXECUTION_ID = :jobExecutionId;
```

## Consulta de steps

```sql
SELECT
    se.STEP_EXECUTION_ID,
    se.JOB_EXECUTION_ID,
    se.STEP_NAME,
    se.STATUS AS STEP_STATUS,
    se.EXIT_CODE AS STEP_EXIT_CODE,
    se.EXIT_MESSAGE AS STEP_EXIT_MESSAGE,
    se.READ_COUNT,
    se.WRITE_COUNT,
    se.COMMIT_COUNT,
    se.ROLLBACK_COUNT,
    se.READ_SKIP_COUNT,
    se.PROCESS_SKIP_COUNT,
    se.WRITE_SKIP_COUNT,
    se.FILTER_COUNT,
    se.START_TIME,
    se.END_TIME,
    TIMESTAMPDIFF(SECOND, se.START_TIME, se.END_TIME) AS DURATION_SECONDS,
    se.LAST_UPDATED
FROM BATCH_STEP_EXECUTION se
WHERE se.JOB_EXECUTION_ID = :jobExecutionId
ORDER BY se.START_TIME ASC;
```

## Consulta de parâmetros do job

Essa consulta pode ser útil em uma evolução para exibir parâmetros de execução.

```sql
SELECT
    jep.*
FROM BATCH_JOB_EXECUTION_PARAMS jep
WHERE jep.JOB_EXECUTION_ID = :jobExecutionId;
```

## Observações importantes

- Algumas execuções podem estar sem `END_TIME` quando estiverem em execução ou travadas.
- `EXIT_MESSAGE` pode conter mensagens grandes.
- Algumas bases podem ter prefixo customizado nas tabelas do Spring Batch.
- É importante configurar timeout nas queries.
- O filtro por data deve considerar timezone da aplicação e do banco.

## Índices recomendados

Caso a volumetria seja alta, avaliar índices nos bancos dos jobs:

```sql
CREATE INDEX IDX_BATCH_JOB_INSTANCE_NAME
ON BATCH_JOB_INSTANCE (JOB_NAME);

CREATE INDEX IDX_BATCH_JOB_EXECUTION_INSTANCE_CREATE_TIME
ON BATCH_JOB_EXECUTION (JOB_INSTANCE_ID, CREATE_TIME);

CREATE INDEX IDX_BATCH_STEP_EXECUTION_JOB_EXECUTION
ON BATCH_STEP_EXECUTION (JOB_EXECUTION_ID);
```

Antes de criar índices em produção, validar com DBA e plano de execução.
