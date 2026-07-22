# 06 - Melhorias Futuras

## Dashboard

Criar tela inicial com indicadores:

- Total de execuções no dia.
- Total de sucessos.
- Total de falhas.
- Jobs em execução.
- Jobs possivelmente travados.
- Tempo médio por job.

## Alertas

Adicionar notificações para:

- Job falhado.
- Job travado.
- Datasource indisponível.
- Aumento anormal de duração.

Possíveis canais:

- E-mail.
- Slack.
- Microsoft Teams.
- Webhook.

## Histórico comparativo

Permitir comparar execuções:

- Duração média dos últimos 7 dias.
- Duração média dos últimos 30 dias.
- Evolução de falhas por job.
- Volume processado por execução.

## Exportação

Permitir exportar dados em:

- CSV.
- XLSX.
- JSON.

## Parâmetros do job

Exibir parâmetros de execução vindos de `BATCH_JOB_EXECUTION_PARAMS`.

## Execution context

Permitir visualizar dados técnicos de:

- `BATCH_JOB_EXECUTION_CONTEXT`
- `BATCH_STEP_EXECUTION_CONTEXT`

Com cuidado para não expor dados sensíveis.

## Controle de acesso por job

Permitir que determinados usuários vejam apenas alguns jobs.

## Configuração dinâmica

Hoje os jobs podem iniciar hard coded ou em `application.yml`.

Futuramente, criar tela administrativa para:

- Cadastrar jobs.
- Cadastrar datasources.
- Ativar/desativar jobs.
- Configurar timeout por job.

## Ações operacionais

Futuramente, avaliar:

- Reexecutar job.
- Parar job.
- Marcar execução como analisada.
- Adicionar comentário operacional sobre uma falha.

Essas ações devem ser avaliadas com cuidado, pois deixam a aplicação de ser apenas leitura.
