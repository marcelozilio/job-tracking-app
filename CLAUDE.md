# Instruções para Claude Code

## Projeto

Sistema de Tracking de Jobs Spring Batch.

A solução deve ser composta por:

- Backend em Spring Boot 3.x com Java 17.
- Frontend em Angular.
- Múltiplos datasources MySQL.
- Consulta direta das tabelas metadata do Spring Batch.

## Documentação obrigatória

Antes de implementar qualquer código, leia todos os arquivos da pasta `docs/`.

Principalmente:

- `docs/01-business-requirements.md`
- `docs/02-architecture.md`
- `docs/03-api-contract.md`
- `docs/04-database.md`
- `docs/05-non-functional-requirements.md`
- `docs/06-future-improvements.md`
- `docs/07-implementation-plan.md`

## Regras técnicas

- Usar Java 17.
- Usar Spring Boot 3.x.
- Usar JdbcTemplate ou NamedParameterJdbcTemplate para consultar tabelas Spring Batch.
- Não usar JPA para tabelas metadata do Spring Batch.
- Criar arquitetura em camadas.
- Separar controller, service, repository, dto, config e exception.
- Criar DTOs claros para resposta da API.
- Não expor dados sensíveis de datasource.
- Preparar suporte para múltiplos datasources.
- Jobs disponíveis devem ser previamente configurados.
- Cada job deve apontar para um datasource específico.

## Antes de implementar

Sempre faça primeiro:

1. Leia os documentos.
2. Analise ambiguidades.
3. Proponha a arquitetura.
4. Gere um plano de implementação.
5. Só implemente após o plano estar claro.

## Estratégia recomendada

Implementar em fases:

1. Estrutura inicial do backend.
2. Configuração de múltiplos datasources.
3. Endpoint de listagem de jobs.
4. Endpoint de listagem de execuções por período.
5. Endpoint de detalhe de execução.
6. Endpoint de steps.
7. Health check dos datasources.
8. Frontend Angular simples.
9. Testes.
10. Ajustes de segurança, logs e observabilidade.
