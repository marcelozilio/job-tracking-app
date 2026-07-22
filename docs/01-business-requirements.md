# 01 - Requisitos de Negócio

## Objetivo

Criar uma aplicação para tracking detalhado da execução de jobs Spring Batch.

A aplicação deve consultar os metadados gerados automaticamente pelo Spring Batch e exibir uma visão clara das execuções, etapas, status, erros e resultado final dos jobs.

## Contexto

Existem vários jobs Spring Batch distribuídos em contextos diferentes, aplicações diferentes e bases de dados diferentes.

Cada aplicação batch possui suas próprias tabelas metadata do Spring Batch.

A nova aplicação de tracking deverá centralizar a visualização dessas informações sem executar ou interferir nos jobs existentes.

## Escopo inicial

A aplicação deve permitir:

- Selecionar um job em uma lista previamente configurada.
- Filtrar execuções por data inicial e data final.
- Visualizar todas as execuções do job no período informado.
- Visualizar o status final da execução.
- Visualizar os steps executados.
- Visualizar o status de cada step.
- Visualizar métricas de cada step.
- Visualizar mensagens de erro quando houver falha.
- Identificar jobs em execução, concluídos, falhados, parados ou com status desconhecido.

## Jobs disponíveis

Os jobs disponíveis para consulta devem ser definidos previamente na aplicação.

Inicialmente, essa configuração pode ser hard coded ou definida em arquivo de configuração.

Cada job deve conter:

- Chave interna do job.
- Nome técnico do job no Spring Batch.
- Nome amigável para exibição.
- Datasource associado.
- Descrição opcional.
- Indicador se está ativo para consulta.

Exemplo conceitual:

```yaml
tracked-jobs:
  - key: import-customers
    jobName: importCustomersJob
    displayName: Importação de Clientes
    datasourceKey: customer-batch
    enabled: true
```

## Fluxo de uso

1. Usuário acessa a aplicação.
2. Frontend consulta os jobs disponíveis.
3. Usuário seleciona um job.
4. Usuário informa data inicial e data final.
5. Frontend consulta a API.
6. API identifica o datasource associado ao job.
7. API consulta as tabelas Spring Batch no banco correto.
8. API retorna as execuções encontradas.
9. Usuário seleciona uma execução.
10. Frontend exibe o detalhe da execução e seus steps.

## Fora do escopo inicial

- Executar jobs manualmente.
- Parar jobs em execução.
- Reiniciar jobs falhados.
- Editar dados das tabelas Spring Batch.
- Criar tracking paralelo fora das tabelas Spring Batch.
- Alertas automáticos.
- Dashboard gerencial avançado.

Esses itens podem ser avaliados em evoluções futuras.
