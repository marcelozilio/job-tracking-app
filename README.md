# Spring Batch Tracker

Aplicação para tracking centralizado de execuções de jobs Spring Batch, consultando diretamente as tabelas metadata geradas pelo framework.

## Estrutura

```
tracking-app/
├── backend/          # API REST — Spring Boot 3.x / Java 17
├── frontend/         # SPA — Angular 17 / Angular Material
├── e2e/              # Testes E2E — Playwright TypeScript
├── docker/           # Scripts de inicialização do banco
│   └── init/
│       ├── 01-customer-batch-schema.sql
│       └── 02-invoice-batch-schema.sql
├── docs/             # Documentação funcional e técnica
├── docker-compose.yml
└── CLAUDE.md
```

## Pré-requisitos

| Ferramenta | Versão mínima |
|---|---|
| Java | 17 |
| Maven | 3.8+ |
| Node.js | 18+ |
| Docker | 20+ |
| Docker Compose | 2+ |

## Execução local rápida

### 1. Subir bancos de dados

```bash
docker compose up -d
```

Aguardar os containers ficarem saudáveis (`healthy`):

```bash
docker compose ps
```

### 2. Iniciar o backend

```bash
cd backend
mvn spring-boot:run
```

A API estará disponível em `http://localhost:8080`.

Credenciais padrão: `admin / admin`

### 3. Iniciar o frontend

```bash
cd frontend
npm install
npm start
```

A aplicação estará disponível em `http://localhost:4200`.

## Variáveis de ambiente

O backend aceita as seguintes variáveis para sobrescrever os valores padrão:

| Variável | Padrão | Descrição |
|---|---|---|
| `APP_USER` | `admin` | Usuário HTTP Basic |
| `APP_PASS` | `admin` | Senha HTTP Basic |
| `CUSTOMER_DB_URL` | `jdbc:mysql://localhost:3307/...` | URL do banco customer |
| `CUSTOMER_DB_USER` | `tracking_user` | Usuário do banco customer |
| `CUSTOMER_DB_PASS` | `tracking_pass` | Senha do banco customer |
| `INVOICE_DB_URL` | `jdbc:mysql://localhost:3308/...` | URL do banco invoice |
| `INVOICE_DB_USER` | `tracking_user` | Usuário do banco invoice |
| `INVOICE_DB_PASS` | `tracking_pass` | Senha do banco invoice |
| `CORS_ALLOWED_ORIGIN` | `http://localhost:4200` | Origem permitida para CORS |
| `LOG_LEVEL` | `INFO` | Nível de log da aplicação |

## Testes

### Testes unitários e de controller

```bash
cd backend
mvn test
```

### Testes funcionais de API (requer Docker)

```bash
cd backend
mvn test -Pfunctional
```

Os testes funcionais sobem automaticamente containers MySQL via Testcontainers.

### Testes E2E (requer backend + frontend rodando)

```bash
cd e2e
npm install
npx playwright install chromium
npx playwright test
```

Ver relatório:

```bash
npx playwright show-report
```

## Endpoints principais

| Método | Endpoint | Descrição |
|---|---|---|
| `GET` | `/api/tracking/jobs` | Lista jobs ativos configurados |
| `GET` | `/api/tracking/jobs/{jobKey}/executions` | Lista execuções paginadas por período |
| `GET` | `/api/tracking/jobs/{jobKey}/executions/{id}` | Detalhe da execução com steps |
| `GET` | `/api/tracking/jobs/{jobKey}/executions/{id}/steps` | Lista steps da execução |
| `GET` | `/api/tracking/summary` | Resumo diário de todos os jobs |
| `GET` | `/api/tracking/health/datasources` | Status de cada datasource |
| `GET` | `/actuator/health` | Health check do Spring Boot |

Todos os endpoints (exceto `/actuator/health` e `/actuator/info`) requerem autenticação HTTP Basic.

## Configurando um novo job

Edite `backend/src/main/resources/application.yml` e adicione uma entrada em `tracking.jobs`:

```yaml
tracking:
  jobs:
    - key: meu-novo-job
      job-name: meuJobSpringBatch
      display-name: Meu Novo Job
      description: Descrição do job
      datasource-key: meu-datasource
      table-prefix: BATCH_
      stuck-threshold-minutes: 60
      max-period-days: 31
      enabled: true

  datasources:
    meu-datasource:
      url: jdbc:mysql://host:3306/meu_banco?...
      username: usuario
      password: senha
```

## Documentação técnica

| Documento | Conteúdo |
|---|---|
| `docs/09-backend.md` | Arquitetura, camadas, packages, datasources, segurança, logs |
| `docs/10-frontend.md` | Stack, estrutura de componentes, routing, signals, build |
| `docs/11-como-rodar-testes.md` | Unitários, funcionais (API), E2E Playwright — comandos e troubleshooting |
| `docs/12-como-rodar-local.md` | Docker Compose, backend, frontend, variáveis de ambiente |
| `docs/03-api-contract.md` | Contrato completo da API REST |
| `docs/04-database.md` | Tabelas do Spring Batch consultadas |
| `docs/08-functional-tests.md` | Estratégia de testes funcionais |
