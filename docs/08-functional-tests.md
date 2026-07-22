# 08 - Testes Funcionais

## Por que testes funcionais?

Os testes unitários e de controller (57 no total) cobrem a lógica isolada de cada camada.
O que eles não verificam:

- Se a query SQL funciona contra um banco MySQL real.
- Se o frontend exibe corretamente os dados vindos do backend.
- Se a autenticação HTTP Basic funciona ponta a ponta.
- Se a paginação retorna o número correto de registros.
- Se a navegação entre telas preserva o estado correto.

Testes funcionais cobrem esse espaço: sistema real, dados reais, sem mocks.

---

## Duas camadas propostas

### Camada 1 — API (Backend)

**Ferramenta recomendada:** RestAssured + Testcontainers (JUnit 5)

**O que testa:**
- Endpoints reais contra MySQL em container.
- Autenticação (401 sem credenciais, 200 com credenciais).
- Paginação com dados inseridos previamente.
- Validação de período (400 para datas inválidas).
- Status codes de erro (404 para job/execução inexistente).
- Formato e campos do JSON de resposta.

**Estrutura sugerida:**

```
backend/src/test/java/com/example/tracking/
├── api/
│   ├── BaseApiTest.java           # setup Testcontainers + RestAssured
│   ├── JobApiTest.java            # GET /api/tracking/jobs
│   ├── ExecutionApiTest.java      # GET /api/tracking/jobs/{key}/executions
│   ├── ExecutionDetailApiTest.java
│   ├── SummaryApiTest.java
│   └── HealthApiTest.java
└── fixture/
    └── BatchDataFixture.java      # insere dados de teste no MySQL
```

**Exemplo de teste:**

```java
@SpringBootTest(webEnvironment = RANDOM_PORT)
@Testcontainers
class ExecutionApiTest extends BaseApiTest {

    @Test
    void listExecutions_returnsPaginatedResults() {
        fixture.insertExecutions("importCustomersJob", 25);

        given()
            .auth().basic("admin", "admin")
            .param("startDate", today())
            .param("endDate", today())
            .param("page", 0)
            .param("size", 10)
        .when()
            .get("/api/tracking/jobs/import-customers/executions")
        .then()
            .statusCode(200)
            .body("totalElements", equalTo(25))
            .body("content.size()", equalTo(10))
            .body("page", equalTo(0));
    }
}
```

---

### Camada 2 — E2E (Frontend + Backend)

**Ferramenta recomendada:** Playwright (TypeScript)

**O que testa:**
- Fluxo completo: abrir tela → filtrar → ver resultado → navegar para detalhe.
- Renderização correta de status badges, durações, steps.
- Comportamento em estados de erro (job inexistente, datasource down).
- Comportamento em estados vazios (sem execuções no período).
- Navegação e roteamento Angular.

**Estrutura sugerida:**

```
e2e/
├── playwright.config.ts
├── fixtures/
│   └── db.fixture.ts              # seed/reset do banco antes dos testes
├── pages/
│   ├── SummaryPage.ts             # Page Object Model
│   ├── ExecutionListPage.ts
│   └── ExecutionDetailPage.ts
└── tests/
    ├── summary.spec.ts
    ├── execution-list.spec.ts
    ├── execution-detail.spec.ts
    └── error-states.spec.ts
```

**Exemplo de teste:**

```typescript
test('summary shows SUCESSO badge after completed execution', async ({ page }) => {
  await db.insertCompletedExecution('importCustomersJob', today());

  const summaryPage = new SummaryPage(page);
  await summaryPage.goto();
  await summaryPage.selectDate(today());
  await summaryPage.refresh();

  const badge = summaryPage.badgeFor('import-customers');
  await expect(badge).toHaveText('SUCESSO');
  await expect(badge).toHaveClass(/status-success/);
});
```

---

## Projeto separado ou no mesmo repo?

**Recomendação: mesma repo, pastas separadas.**

```
tracking-app/
├── backend/         (já existe)
├── frontend/        (já existe)
├── e2e/             (novo — Playwright E2E)
│   ├── package.json
│   ├── playwright.config.ts
│   └── tests/
├── docker-compose.yml
└── docs/
```

Os testes de API (RestAssured) ficam em `backend/src/test/` com profile `functional`
para não rodarem junto com os testes unitários no `mvn test` padrão.

**Para rodar os unitários:**
```bash
mvn test
```

**Para rodar os testes funcionais de API:**
```bash
mvn test -Pfunctional
```

**Para rodar os E2E:**
```bash
cd e2e && npx playwright test
```

---

## Pré-requisitos de ambiente

Os testes funcionais precisam de:

| Recurso | Solução |
|---|---|
| MySQL para testes de API | Testcontainers (sobe automaticamente) |
| Backend rodando para E2E | `docker compose up` ou CI pipeline |
| Frontend rodando para E2E | `ng serve` ou `ng build` + servidor estático |
| Dados controlados | Fixture que seed/reset antes de cada teste |

---

## Cenários prioritários

### API

| Endpoint | Cenário |
|---|---|
| `GET /jobs` | Retorna lista com jobs ativos |
| `GET /jobs/{key}/executions` | Paginação correta com 25+ registros |
| `GET /jobs/{key}/executions` | 400 quando período excede máximo |
| `GET /jobs/{key}/executions` | 404 para job inexistente |
| `GET /jobs/{key}/executions/{id}` | Retorna steps embutidos |
| `GET /jobs/{key}/executions/{id}` | 404 para execução de outro job |
| `GET /summary` | Retorna `NO_EXECUTION` quando sem dados no dia |
| `GET /summary` | Retorna `possibleStuck: true` quando ultrapassado threshold |
| `GET /health/datasources` | Retorna UP quando banco acessível |
| Qualquer endpoint | 401 sem credenciais |

### E2E

| Tela | Cenário |
|---|---|
| Resumo | Abre com data de hoje por padrão |
| Resumo | Cards mostram badge correto para cada status |
| Resumo | Filtro por job específico funciona |
| Execuções | Busca retorna linhas com duração formatada |
| Execuções | Clicar na linha navega para detalhe |
| Execuções | Paginação avança e retrocede |
| Detalhe | Exibe todos os steps com contadores |
| Detalhe | Botão voltar retorna para lista |
| Erro | ID inexistente exibe mensagem de erro |

---

## Quando implementar

Os testes funcionais fazem parte do **Épico 5 (Ajustes finais)**, mas podem ser
implementados em paralelo ou em um épico próprio dependendo da prioridade do time.

A infraestrutura básica (Docker, Playwright já instalado na máquina, Testcontainers)
já está disponível — o custo de configuração inicial é baixo.
