# 12 - Como Rodar Localmente

## Pré-requisitos

| Ferramenta | Versão mínima | Verificação |
|---|---|---|
| Java (JDK) | 17 | `java -version` |
| Maven | 3.8 | `mvn -version` |
| Node.js | 18 | `node --version` |
| Docker | 20 | `docker --version` |
| Docker Compose | 2 | `docker compose version` |

Certifique-se de que `JAVA_HOME` aponta para o JDK 17 antes de iniciar o backend.

---

## Visão geral do ambiente local

```
┌──────────────────────────────────────────────────────────────┐
│  Máquina local                                               │
│                                                              │
│   ┌─────────────┐     ┌─────────────┐                       │
│   │  Frontend   │────▶│   Backend   │                       │
│   │ :4200       │     │ :8080       │                       │
│   └─────────────┘     └──────┬──────┘                       │
│                               │                              │
│   ┌────────────────────────────▼──────────────────────────┐  │
│   │  Docker                                               │  │
│   │                                                       │  │
│   │  tracking-mysql-customer :3307 (customer_batch)       │  │
│   │  tracking-mysql-invoice  :3308 (invoice_batch)        │  │
│   └───────────────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────────────────┘
```

---

## Passo a passo

### Passo 1 — Clonar o repositório

```bash
git clone <url-do-repositorio>
cd tracking-app
```

### Passo 2 — Subir os bancos de dados

Os bancos de desenvolvimento sobem em containers Docker com dados de exemplo já inseridos.

```bash
docker compose up -d
```

Aguardar os containers ficarem saudáveis:

```bash
docker compose ps
```

Saída esperada (pode demorar até 30 segundos na primeira execução — o MySQL precisa inicializar):

```
NAME                      STATUS
tracking-mysql-customer   Up X seconds (healthy)
tracking-mysql-invoice    Up X seconds (healthy)
```

Os bancos são inicializados com dados de amostra (execuções simuladas com timestamps relativos ao momento de criação dos containers).

### Passo 3 — Iniciar o backend

```bash
cd backend
mvn spring-boot:run
```

Aguardar a mensagem de startup:

```
Started TrackingApplication in X.XXX seconds
```

O backend está disponível em `http://localhost:8080`.

Verificação rápida:
```bash
curl http://localhost:8080/actuator/health
# {"status":"UP"}
```

### Passo 4 — Iniciar o frontend

Em outra aba do terminal:

```bash
cd frontend
npm install        # apenas na primeira execução ou após mudanças em package.json
npm start
```

Aguardar a mensagem:

```
Application bundle generation complete.
Local:   http://localhost:4200/
```

Abra `http://localhost:4200` no navegador.

---

## Credenciais padrão

| Campo | Valor |
|---|---|
| Usuário | `admin` |
| Senha | `admin` |

O frontend já usa essas credenciais automaticamente via `AuthInterceptor`. Para acessar a API diretamente:

```bash
curl -u admin:admin http://localhost:8080/api/tracking/jobs
```

---

## Portas utilizadas

| Serviço | Porta |
|---|---|
| Backend (Spring Boot) | 8080 |
| Frontend (Angular dev server) | 4200 |
| MySQL customer (dev) | 3307 |
| MySQL invoice (dev) | 3308 |
| MySQL customer (testes) | 3317 |
| MySQL invoice (testes) | 3318 |

---

## Parar o ambiente

```bash
# Parar os containers
docker compose down

# Para também remover os volumes (apaga os dados do banco)
docker compose down -v
```

O backend e o frontend são parados com `Ctrl+C` no terminal onde foram iniciados.

---

## Recriar os dados de exemplo

Se os dados do banco estiverem inconsistentes ou você quiser recriar com timestamps atualizados:

```bash
docker compose down -v
docker compose up -d
```

O script de inicialização usa `NOW()` do MySQL para gerar timestamps relativos ao momento de criação, então os dados sempre ficam com datas recentes.

---

## Configuração por variáveis de ambiente

Todas as configurações sensíveis podem ser sobrescritas via variáveis de ambiente sem alterar o código:

```bash
# Exemplo: credenciais customizadas e banco em host remoto
APP_USER=operador \
APP_PASS=senha_segura \
CUSTOMER_DB_URL=jdbc:mysql://db-prod:3306/customer_batch?serverTimezone=America/Sao_Paulo \
CUSTOMER_DB_USER=app_user \
CUSTOMER_DB_PASS=app_pass \
INVOICE_DB_URL=jdbc:mysql://db-prod:3306/invoice_batch?serverTimezone=America/Sao_Paulo \
INVOICE_DB_USER=app_user \
INVOICE_DB_PASS=app_pass \
CORS_ALLOWED_ORIGIN=https://frontend.minha-empresa.internal \
LOG_LEVEL=DEBUG \
mvn spring-boot:run
```

Lista completa de variáveis de ambiente:

| Variável | Padrão | Descrição |
|---|---|---|
| `APP_USER` | `admin` | Usuário HTTP Basic |
| `APP_PASS` | `admin` | Senha HTTP Basic |
| `CUSTOMER_DB_URL` | `jdbc:mysql://localhost:3307/...` | JDBC URL do banco customer |
| `CUSTOMER_DB_USER` | `tracking_user` | Usuário do banco customer |
| `CUSTOMER_DB_PASS` | `tracking_pass` | Senha do banco customer |
| `INVOICE_DB_URL` | `jdbc:mysql://localhost:3308/...` | JDBC URL do banco invoice |
| `INVOICE_DB_USER` | `tracking_user` | Usuário do banco invoice |
| `INVOICE_DB_PASS` | `tracking_pass` | Senha do banco invoice |
| `CORS_ALLOWED_ORIGIN` | `http://localhost:4200` | Origem CORS permitida |
| `LOG_LEVEL` | `INFO` | Nível de log da aplicação |

---

## Profile local (alternativa às variáveis de ambiente)

Como alternativa, copie `backend/src/main/resources/application-local.yml` e sobrescreva os valores:

```bash
cp backend/src/main/resources/application-local.yml backend/src/main/resources/application-local.yml.bak
# edite application-local.yml com suas configurações

cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

O arquivo `application-local.yml` está no `.gitignore` para evitar que credenciais reais sejam versionadas.

---

## Verificando se tudo está funcionando

### Backend

```bash
# Health geral
curl http://localhost:8080/actuator/health

# Lista de jobs configurados
curl -u admin:admin http://localhost:8080/api/tracking/jobs

# Status dos datasources
curl -u admin:admin http://localhost:8080/api/tracking/health/datasources

# Resumo de hoje
curl -u admin:admin "http://localhost:8080/api/tracking/summary?date=$(date +%Y-%m-%d)"
```

### Frontend

Abra `http://localhost:4200` no navegador. Você deve ver:
- Toolbar azul "Spring Batch Tracker" com links "Resumo Diário" e "Execuções"
- Tela de resumo com cards para cada job configurado
- Status badges coloridos (verde para SUCESSO, azul para EM EXECUÇÃO, etc.)

---

## Troubleshooting

### Porta 8080 já em uso

```bash
# Verificar qual processo está usando a porta
netstat -ano | findstr :8080      # Windows
lsof -i :8080                    # Linux/Mac

# Matar o processo ou trocar a porta no application.yml:
# server.port: 8081
```

### Backend falha com "HikariPool - Connection is not available"

O banco não está rodando ou não está saudável. Verifique:
```bash
docker compose ps
docker compose logs mysql-customer
```

### Frontend não carrega dados (tela em branco ou erro)

Verifique se o backend está rodando:
```bash
curl http://localhost:8080/actuator/health
```

Se o backend estiver em porta diferente de 8080, atualize `frontend/src/environments/environment.ts`:
```typescript
export const environment = {
  apiUrl: 'http://localhost:8081',  // nova porta
  ...
};
```

### `mvn spring-boot:run` usa Java 8 em vez de Java 17

Configure `JAVA_HOME` antes de rodar:

**Windows:**
```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
mvn spring-boot:run
```

**Linux/Mac:**
```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk
export PATH=$JAVA_HOME/bin:$PATH
mvn spring-boot:run
```

### `npm start` falha com "Node.js version not supported"

O Angular 17 requer Node.js 18+. Verifique:
```bash
node --version   # deve mostrar v18.x ou superior
```

Se necessário, use o nvm para trocar de versão:
```bash
nvm use 18
```
