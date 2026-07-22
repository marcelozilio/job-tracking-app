# 11 - Como Rodar os Testes

## Visão geral das suítes

O projeto tem três camadas de testes:

| Suite | Tecnologia | Total | Requer infra? | Comando |
|---|---|---|---|---|
| Unitários + Controller | JUnit 5 + Mockito + MockMvc | 57 | Não | `mvn test` |
| Funcionais de API | RestAssured + Spring Boot Test | 28 | MySQL via Docker | `mvn test -Pfunctional` |
| E2E | Playwright TypeScript | 17 | Frontend + Backend | `npx playwright test` |

---

## 1. Testes unitários e de controller

Testam a lógica de negócio em isolamento — sem banco de dados, sem contexto Spring completo onde possível.

### Pré-requisitos

- Java 17
- Maven 3.8+
- JAVA_HOME apontando para o JDK 17

### Executar

```bash
cd backend
mvn test
```

### O que é testado

| Classe de teste | O que cobre |
|---|---|
| `StatusMapperTest` | Normalização de todos os status do Spring Batch, cálculo de duração, isPossibleStuck, truncamento de mensagem de saída |
| `JobServiceTest` | Listagem de jobs ativos ordenados, resolução por chave, jobs desabilitados |
| `TrackingServiceTest` | Paginação, validação de período (máximo de dias, endDate antes de startDate), detalhe com steps, steps sem execução |
| `SummaryServiceTest` | Resumo com/sem execuções no dia, datasource indisponível (degradação graciosa), filtro por job específico |
| `JobControllerTest` | Endpoint GET /jobs via MockMvc standalone |
| `ExecutionControllerTest` | Endpoints GET /executions, /executions/{id}, /executions/{id}/steps — incluindo erros 400 e 404 |

### Saída esperada

```
Tests run: 57, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

---

## 2. Testes funcionais de API

Testam os endpoints reais com banco MySQL real, rodando o Spring Boot em porta aleatória. Cobrem o sistema ponta a ponta da camada HTTP até o banco.

### Pré-requisitos

- Todos os pré-requisitos da suite 1
- Docker e Docker Compose

### Passo 1 — Subir os bancos de teste

Os bancos de teste usam portas diferentes (3317 e 3318) para não conflitar com o banco de desenvolvimento.

```bash
# Na raiz do projeto
docker compose -f docker-compose.test.yml up -d
```

Aguardar os containers ficarem saudáveis:

```bash
docker compose -f docker-compose.test.yml ps
```

Saída esperada:
```
NAME                          STATUS
tracking-mysql-customer-test  Up X seconds (healthy)
tracking-mysql-invoice-test   Up X seconds (healthy)
```

### Passo 2 — Executar os testes

```bash
cd backend
mvn test -Pfunctional
```

### Passo 3 — Parar os bancos de teste (opcional)

```bash
docker compose -f docker-compose.test.yml down
```

Os bancos de teste usam `tmpfs` (sem volumes persistentes), então os dados são descartados ao parar os containers.

### O que é testado

| Classe | Cenários |
|---|---|
| `JobApiTest` | Lista jobs, autenticação (401 sem credenciais), ordenação |
| `ExecutionApiTest` | Paginação com 25 registros, validação de período (400), job inexistente (404), execução de outro job (404), sem dados no período |
| `SummaryApiTest` | Resumo vazio (`NO_EXECUTION`), execução concluída (`SUCCESS`), múltiplas execuções, filtro por job, data obrigatória (400), job inexistente (404) |
| `HealthApiTest` | Actuator (público), datasources UP, headers de segurança presentes, `X-Request-Id` no response |

### Personalizar as URLs dos bancos de teste

Por padrão, os testes usam `localhost:3317` e `localhost:3318`. Para sobrescrever via variáveis de ambiente:

```bash
FUNC_CUSTOMER_DB_URL=jdbc:mysql://outro-host:3317/customer_batch_test?... \
FUNC_INVOICE_DB_URL=jdbc:mysql://outro-host:3318/invoice_batch_test?... \
mvn test -Pfunctional
```

### Saída esperada

```
Tests run: 28, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

---

## 3. Testes E2E com Playwright

Testam o frontend Angular integrado ao backend real. O Playwright abre um browser Chromium headless e interage com a aplicação como um usuário faria.

### Pré-requisitos

- Node.js 18+
- Frontend rodando em `http://localhost:4200`
- Backend rodando em `http://localhost:8080`
- Bancos de desenvolvimento com dados (`docker compose up -d`)

Para subir o backend e o frontend veja o documento `12-como-rodar-local.md`.

### Primeira execução — instalar dependências e browser

```bash
cd e2e
npm install
npx playwright install chromium
```

### Executar todos os testes

```bash
cd e2e
npx playwright test
```

### Executar um arquivo específico

```bash
npx playwright test tests/summary.spec.ts
```

### Executar com browser visível (modo headed)

```bash
npx playwright test --headed
```

### Abrir o Playwright UI (modo interativo)

```bash
npx playwright test --ui
```

### Ver relatório HTML após execução

```bash
npx playwright show-report
```

### O que é testado

| Arquivo | Cenários |
|---|---|
| `summary.spec.ts` | Data padrão (hoje), toolbar/navegação, badges de status, estado vazio com "Sem Execução", filtro por job específico, redirect `/` → `/summary` |
| `execution-list.spec.ts` | Filtros visíveis, opções no dropdown, botão desabilitado sem job, tabela com badges, navegação para detalhe, estado vazio com mensagem |
| `execution-detail.spec.ts` | Headers da execução, tabela de steps com colunas, botão voltar, erro para ID inexistente, erro para job inexistente |

### Configuração do browser

O Playwright está configurado com:
- Timezone: `America/Sao_Paulo`
- Locale: `pt-BR`
- Screenshot e trace capturados automaticamente em caso de falha (`test-results/`)

---

## Rodando todas as suítes em sequência

```bash
# 1. Bancos de desenvolvimento
docker compose up -d

# 2. Bancos de teste (em outra aba ou em background)
docker compose -f docker-compose.test.yml up -d

# 3. Testes unitários
cd backend && mvn test && cd ..

# 4. Testes funcionais
cd backend && mvn test -Pfunctional && cd ..

# 5. Backend em background (necessário para E2E)
cd backend && mvn spring-boot:run &
cd ..

# 6. Frontend em background
cd frontend && npm start &
cd ..

# 7. Aguardar serviços (ou verificar manualmente)
# curl http://localhost:8080/actuator/health
# curl http://localhost:4200

# 8. Testes E2E
cd e2e && npx playwright test && cd ..
```

---

## Troubleshooting

### `mvn test` falha com "Could not find JVM"

Verifique se `JAVA_HOME` aponta para o JDK 17:
```bash
echo $JAVA_HOME
java -version   # deve mostrar 17.x
```

### Testes funcionais falham com "Connection refused"

Os bancos de teste não estão rodando. Execute:
```bash
docker compose -f docker-compose.test.yml up -d
docker compose -f docker-compose.test.yml ps
```

### Testes E2E falham com "net::ERR_CONNECTION_REFUSED"

O frontend ou o backend não está rodando. Verifique:
```bash
curl http://localhost:8080/actuator/health  # backend
curl http://localhost:4200                  # frontend
```

### Playwright não encontra o Chromium

```bash
cd e2e
npx playwright install chromium
```
