# 10 - Frontend

## Visão geral

SPA Angular que consome a API do backend e exibe o tracking de jobs Spring Batch em três telas: resumo diário, listagem de execuções com paginação e detalhe de execução com steps.

---

## Stack

| Tecnologia | Versão | Papel |
|---|---|---|
| Angular | 17 | Framework SPA |
| Angular Material | 17 | Componentes de UI (tabela, seletor, paginador, cards) |
| Angular CDK | 17 | Infraestrutura de componentes |
| TypeScript | 5.4 | Linguagem |
| RxJS | 7.8 | Reatividade (Observables para HTTP) |
| Zone.js | 0.14 | Change detection |
| Node.js | 18+ | Runtime para build e desenvolvimento |

### Padrões Angular utilizados

- **Standalone Components** — sem NgModule; cada componente declara seus próprios imports
- **Signals** — `signal()`, `computed()` para estado local reativo (sem NgRx)
- **Control flow blocks** — `@if`, `@for` (sintaxe Angular 17+)
- **`withComponentInputBinding()`** — parâmetros de rota injetados como `input()` nos componentes

---

## Arquitetura

```
src/app/
│
├── app.component.ts/.html      # Shell: toolbar + <router-outlet>
├── app.config.ts               # Providers globais
│   ├── provideRouter(routes, withComponentInputBinding())
│   ├── provideHttpClient(withInterceptors([authInterceptor]))
│   └── provideAnimationsAsync()
│
├── app.routes.ts               # Rotas lazy-loaded (carrega chunk separado por tela)
│
├── core/
│   ├── interceptors/
│   │   └── auth.interceptor.ts   # Adiciona Authorization: Basic <b64> em todo request HTTP
│   ├── models/
│   │   ├── job.model.ts          # interface Job
│   │   └── execution.model.ts    # interfaces: JobExecution, ExecutionDetail, StepExecution,
│   │                             #             PagedResponse, JobSummary, DatasourceHealth,
│   │                             #             NormalizedStatus (union type)
│   └── services/
│       ├── execution.service.ts  # listExecutions, getDetail, listSteps
│       ├── health.service.ts     # checkDatasources
│       ├── job.service.ts        # listJobs
│       └── summary.service.ts    # getSummary
│
├── features/
│   ├── executions/
│   │   ├── execution-detail/
│   │   │   ├── execution-detail.component.ts   # Detalhe + steps
│   │   │   └── execution-detail.component.html
│   │   └── execution-list/
│   │       ├── execution-list.component.ts     # Tabela paginada + filtros
│   │       └── execution-list.component.html
│   └── summary/
│       ├── summary.component.ts               # Cards de resumo diário
│       └── summary.component.html
│
└── shared/
    ├── components/
    │   └── status-badge/
    │       └── status-badge.component.ts   # Chip colorido por NormalizedStatus
    └── pipes/
        └── duration.pipe.ts               # Formata segundos: 45s / 3m 10s / 2h 15m
```

---

## Rotas

| URL | Componente | Descrição |
|---|---|---|
| `/` | — | Redireciona para `/summary` |
| `/summary` | `SummaryComponent` | Lazy-loaded |
| `/executions` | `ExecutionListComponent` | Lazy-loaded |
| `/executions/:jobKey/:jobExecutionId` | `ExecutionDetailComponent` | Lazy-loaded; parâmetros injetados via `input()` |

Todas as rotas carregam o componente sob demanda (`loadComponent`), gerando chunks separados no build de produção.

---

## Comunicação com o backend

O `authInterceptor` intercepta todo request HTTP e adiciona o header:
```
Authorization: Basic <base64(user:password)>
```

As credenciais vêm de `src/environments/environment.ts`:
```typescript
export const environment = {
  production: false,
  apiUrl: 'http://localhost:8080',
  apiUser: 'admin',
  apiPass: 'admin',
};
```

Para produção, `environment.prod.ts` é injetado pelo build via `fileReplacements` no `angular.json`.

---

## Gerenciamento de estado

Cada componente gerencia seu próprio estado local com Signals:

```typescript
// Exemplo em SummaryComponent
jobs             = signal<Job[]>([]);
selectedJobKeys  = signal<string[]>([]);
selectedDate     = signal<string>(this.today());
summary          = signal<JobSummary[]>([]);
isLoading        = signal(false);
error            = signal<string | null>(null);

// Computados derivados automaticamente
hasData      = computed(() => this.summary().length > 0);
successCount = computed(() => this.summary().filter(j => j.normalizedStatus === 'SUCCESS').length);
```

Sem store global. Cada tela tem seu ciclo de vida independente. Dados não são compartilhados entre componentes (o backend é fonte da verdade).

---

## Componentes compartilhados

### StatusBadgeComponent

Chip colorido com texto traduzido para o NormalizedStatus:

| NormalizedStatus | Label PT | Cor |
|---|---|---|
| `SUCCESS` | Sucesso | Verde |
| `ERROR` | Erro | Vermelho |
| `RUNNING` | Em Execução | Azul |
| `STOPPED` | Parado | Laranja |
| `ABANDONED` | Abandonado | Roxo |
| `UNKNOWN` | Desconhecido | Cinza |
| `NO_EXECUTION` | Sem Execução | Cinza claro |

Uso: `<app-status-badge [status]="execution.normalizedStatus" />`

### DurationPipe

Transforma segundos em texto legível:

| Entrada | Saída |
|---|---|
| `null` | `—` |
| `45` | `45s` |
| `190` | `3m 10s` |
| `7200` | `2h` |
| `7800` | `2h 10m` |

Uso: `{{ execution.durationSeconds | duration }}`

---

## Infraestrutura de build

### Desenvolvimento

```bash
npm start        # ng serve --configuration development
```

O servidor de desenvolvimento escuta na porta 4200. Hot reload automático ao editar arquivos.

### Produção

```bash
npm run build    # ng build --configuration production
```

Gera em `dist/tracking-frontend/browser/`:
- Bundles otimizados com tree-shaking
- Hash nos nomes dos arquivos para cache-busting
- Componentes carregados sob demanda (lazy chunks separados por tela)

### Tamanhos de bundle (referência)

| Tipo | Tamanho comprimido |
|---|---|
| Initial (framework + material) | ~115 kB |
| `summary-component` chunk | ~2 kB |
| `execution-list-component` chunk | ~5 kB |
| `execution-detail-component` chunk | ~3 kB |

---

## Configurando para outro ambiente

Para apontar para um backend em outro host, edite `src/environments/environment.ts`:

```typescript
export const environment = {
  production: false,
  apiUrl: 'https://api.minha-empresa.internal',
  apiUser: 'tracking_user',
  apiPass: 'senha_segura',
};
```

Para produção, edite `src/environments/environment.prod.ts` e faça o build com:
```bash
npm run build
```

As variáveis de `environment.prod.ts` são injetadas automaticamente pelo Angular CLI via `fileReplacements`.
