# Frontend — Spring Batch Tracker

SPA Angular para visualização de execuções Spring Batch.

## Stack

- Angular 17 (Standalone Components, Signals)
- Angular Material 17
- Angular Router com `withComponentInputBinding`
- HttpClient com interceptor HTTP Basic

## Execução

```bash
npm install
npm start
```

Acesse `http://localhost:4200`.

O backend deve estar rodando em `http://localhost:8080` com credenciais `admin/admin`.

## Build de produção

```bash
npm run build
```

Os artefatos são gerados em `dist/tracking-frontend/`.

## Estrutura

```
src/app/
├── app.component.ts/.html      # Shell com toolbar e router-outlet
├── app.config.ts               # Providers (router, http, animations)
├── app.routes.ts               # Rotas lazy-loaded
├── core/
│   ├── interceptors/
│   │   └── auth.interceptor.ts # Adiciona Authorization: Basic em todo request
│   ├── models/
│   │   ├── job.model.ts
│   │   └── execution.model.ts
│   └── services/
│       ├── job.service.ts
│       ├── execution.service.ts
│       ├── summary.service.ts
│       └── health.service.ts
├── features/
│   ├── summary/                # Tela de resumo diário
│   └── executions/
│       ├── execution-list/     # Tabela com filtros
│       └── execution-detail/   # Detalhe + steps
└── shared/
    ├── components/
    │   └── status-badge/       # Badge colorido por NormalizedStatus
    └── pipes/
        └── duration.pipe.ts    # Formata segundos: 30m 15s / 2h 10m
```

## Configurando o ambiente

Edite `src/environments/environment.ts`:

```typescript
export const environment = {
  production: false,
  apiUrl: 'http://localhost:8080',
  apiUser: 'admin',
  apiPass: 'admin',
};
```

Para produção, edite `src/environments/environment.prod.ts`.

## Rotas

| Rota | Componente | Descrição |
|---|---|---|
| `/` | — | Redireciona para `/summary` |
| `/summary` | SummaryComponent | Resumo diário de todos os jobs |
| `/executions` | ExecutionListComponent | Lista paginada com filtros |
| `/executions/:jobKey/:jobExecutionId` | ExecutionDetailComponent | Detalhe + steps |
