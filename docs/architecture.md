# Arquitetura da Solução — Spring Batch Tracking

## Visão geral

```
┌─────────────────────────────────┐
│        Frontend Angular 20       │
│  Standalone · Material · Signals │
└────────────────┬────────────────┘
                 │ HTTP Basic (Authorization header)
                 ▼
┌─────────────────────────────────┐
│     Backend Spring Boot 3.x      │
│          Java 17 · REST API      │
├─────────────────────────────────┤
│  Controller → Service → Repo     │
│       ↓                          │
│  DataSourceRegistry              │
│  ├── customer JdbcTemplate       │
│  ├── invoice  JdbcTemplate       │
│  └── ...      JdbcTemplate       │
└──────┬───────────┬───────────────┘
       ▼           ▼
  MySQL            MySQL
  customer_batch   invoice_batch
  (Spring Batch    (Spring Batch
   metadata)        metadata)
```

---

## 1. Estrutura Maven

### 1.1 Organização de diretórios

```
tracking-app/
├── backend/
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/com/example/tracking/
│       │   └── resources/
│       │       ├── application.yml
│       │       └── application-local.yml   ← gitignore, valores locais
│       └── test/
│           └── java/com/example/tracking/
├── frontend/
│   ├── package.json
│   ├── angular.json
│   └── src/
├── docker/
│   └── init/
│       ├── 01-customer-batch-schema.sql
│       └── 02-invoice-batch-schema.sql
├── docker-compose.yml
└── docs/
```

### 1.2 pom.xml — dependências principais

```xml
<parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>3.3.x</version>
</parent>

<properties>
    <java.version>17</java.version>
</properties>

<dependencies>
    <!-- Web -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-web</artifactId>
    </dependency>

    <!-- JDBC (JdbcTemplate / NamedParameterJdbcTemplate) -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-jdbc</artifactId>
    </dependency>

    <!-- Security - HTTP Basic -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-security</artifactId>
    </dependency>

    <!-- Actuator -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-actuator</artifactId>
    </dependency>

    <!-- ConfigurationProperties processor -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-configuration-processor</artifactId>
        <optional>true</optional>
    </dependency>

    <!-- MySQL -->
    <dependency>
        <groupId>com.mysql</groupId>
        <artifactId>mysql-connector-j</artifactId>
        <scope>runtime</scope>
    </dependency>

    <!-- HikariCP (incluído no spring-boot-starter-jdbc) -->

    <!-- Validation -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-validation</artifactId>
    </dependency>

    <!-- Testes -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-test</artifactId>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>org.springframework.security</groupId>
        <artifactId>spring-security-test</artifactId>
        <scope>test</scope>
    </dependency>
</dependencies>
```

---

## 2. Pacotes Java

```
com.example.tracking/
├── TrackingApplication.java
├── config/
│   ├── DataSourceConfig.java
│   ├── SecurityConfig.java
│   ├── WebConfig.java
│   └── TrackedJobsProperties.java
├── controller/
│   ├── JobController.java
│   ├── ExecutionController.java
│   ├── SummaryController.java
│   └── HealthController.java
├── datasource/
│   └── DataSourceRegistry.java
├── dto/
│   ├── request/
│   │   ├── ExecutionFilterRequest.java
│   │   └── SummaryRequest.java
│   └── response/
│       ├── JobDto.java
│       ├── JobExecutionDto.java
│       ├── ExecutionDetailDto.java
│       ├── StepExecutionDto.java
│       ├── PagedResponse.java
│       ├── DatasourceHealthDto.java
│       ├── JobSummaryDto.java
│       └── ApiErrorDto.java
├── exception/
│   ├── JobNotFoundException.java
│   ├── DatasourceUnavailableException.java
│   ├── InvalidDateRangeException.java
│   ├── TrackingQueryException.java
│   └── GlobalExceptionHandler.java
├── model/
│   ├── TrackedJob.java
│   ├── TrackedDatasource.java
│   └── NormalizedStatus.java
├── repository/
│   ├── JobExecutionRepository.java
│   └── StepExecutionRepository.java
└── service/
    ├── JobService.java
    ├── TrackingService.java
    ├── SummaryService.java
    ├── HealthService.java
    └── StatusMapper.java
```

---

## 3. Camada de Configuração

### 3.1 TrackedJobsProperties.java

Mapeia o bloco `tracking:` do `application.yml` para objetos Java.

```java
@ConfigurationProperties(prefix = "tracking")
@Validated
public class TrackedJobsProperties {

    @Valid
    private List<JobProperties> jobs = new ArrayList<>();

    @Valid
    private Map<String, DatasourceProperties> datasources = new LinkedHashMap<>();

    private SecurityProperties security = new SecurityProperties();

    // getters/setters

    public static class JobProperties {
        @NotBlank private String key;
        @NotBlank private String jobName;
        @NotBlank private String displayName;
        private String description;
        @NotBlank private String datasourceKey;
        private String tablePrefix = "BATCH_";
        private int stuckThresholdMinutes = 60;
        private int maxPeriodDays = 31;
        private boolean enabled = true;
        // getters/setters
    }

    public static class DatasourceProperties {
        @NotBlank private String url;
        @NotBlank private String username;
        @NotBlank private String password;
        private HikariProperties hikari = new HikariProperties();
        // getters/setters
    }

    public static class HikariProperties {
        private String poolName;
        private int maximumPoolSize = 5;
        private int minimumIdle = 1;
        private long connectionTimeout = 5000;
        private long queryTimeout = 10000;
        private long idleTimeout = 300000;
        private long maxLifetime = 600000;
        // getters/setters
    }

    public static class SecurityProperties {
        private List<UserProperties> users = new ArrayList<>();
        // getters/setters
    }

    public static class UserProperties {
        @NotBlank private String username;
        @NotBlank private String password;
        private String roles = "USER";
        // getters/setters
    }
}
```

### 3.2 application.yml

```yaml
server:
  port: 8080

spring:
  application:
    name: tracking-app
  jackson:
    serialization:
      write-dates-as-timestamps: false
    time-zone: America/Sao_Paulo
  autoconfigure:
    exclude:
      - org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration

management:
  endpoints:
    web:
      exposure:
        include: health,info
  endpoint:
    health:
      show-details: never

tracking:
  security:
    users:
      - username: ${APP_USER}
        password: ${APP_PASS}
        roles: USER

  jobs:
    - key: import-customers
      job-name: importCustomersJob
      display-name: Importação de Clientes
      description: Importa clientes do sistema legado
      datasource-key: customer
      table-prefix: BATCH_
      stuck-threshold-minutes: 60
      max-period-days: 31
      enabled: true

    - key: process-invoices
      job-name: processInvoicesJob
      display-name: Processamento de Faturas
      datasource-key: invoice
      table-prefix: BATCH_
      stuck-threshold-minutes: 120
      max-period-days: 31
      enabled: true

  datasources:
    customer:
      url: ${CUSTOMER_DB_URL}
      username: ${CUSTOMER_DB_USER}
      password: ${CUSTOMER_DB_PASS}
      hikari:
        pool-name: customer-pool
        maximum-pool-size: 5
        minimum-idle: 1
        connection-timeout: 5000
        query-timeout: 10000
        idle-timeout: 300000
        max-lifetime: 600000

    invoice:
      url: ${INVOICE_DB_URL}
      username: ${INVOICE_DB_USER}
      password: ${INVOICE_DB_PASS}
      hikari:
        pool-name: invoice-pool
        maximum-pool-size: 5
        minimum-idle: 1
        connection-timeout: 5000
        query-timeout: 10000
        idle-timeout: 300000
        max-lifetime: 600000
```

---

## 4. Múltiplos Datasources

### 4.1 Estratégia

Cada entrada em `tracking.datasources` gera um `DataSource` HikariCP e um `JdbcTemplate` independentes, criados no startup via `DataSourceConfig`. Nenhum bean de datasource é exposto ao autoconfiguração do Spring (o `DataSourceAutoConfiguration` é excluído).

Os templates são armazenados no `DataSourceRegistry` e recuperados em runtime pela chave (`datasourceKey`) do job.

```
application.yml
  tracking.datasources.customer  →  DataSourceConfig  →  HikariDataSource (customer-pool)
                                                      →  JdbcTemplate
                                                      →  DataSourceRegistry.register("customer", template)

  tracking.datasources.invoice   →  DataSourceConfig  →  HikariDataSource (invoice-pool)
                                                      →  JdbcTemplate
                                                      →  DataSourceRegistry.register("invoice", template)
```

### 4.2 DataSourceRegistry.java

```java
@Component
public class DataSourceRegistry {

    private final Map<String, JdbcTemplate> registry = new ConcurrentHashMap<>();

    public void register(String key, JdbcTemplate jdbcTemplate) {
        registry.put(key, jdbcTemplate);
    }

    public JdbcTemplate get(String key) {
        JdbcTemplate template = registry.get(key);
        if (template == null) {
            throw new DatasourceUnavailableException("Datasource não encontrado: " + key);
        }
        return template;
    }

    public boolean contains(String key) {
        return registry.containsKey(key);
    }

    public Set<String> keys() {
        return Collections.unmodifiableSet(registry.keySet());
    }
}
```

### 4.3 DataSourceConfig.java

```java
@Configuration
@EnableConfigurationProperties(TrackedJobsProperties.class)
public class DataSourceConfig {

    @Bean
    public DataSourceRegistry dataSourceRegistry(TrackedJobsProperties properties) {
        DataSourceRegistry registry = new DataSourceRegistry();

        properties.getDatasources().forEach((key, props) -> {
            HikariConfig hikariConfig = new HikariConfig();
            hikariConfig.setPoolName(key + "-pool");
            hikariConfig.setJdbcUrl(props.getUrl());
            hikariConfig.setUsername(props.getUsername());
            hikariConfig.setPassword(props.getPassword());
            hikariConfig.setMaximumPoolSize(props.getHikari().getMaximumPoolSize());
            hikariConfig.setMinimumIdle(props.getHikari().getMinimumIdle());
            hikariConfig.setConnectionTimeout(props.getHikari().getConnectionTimeout());
            hikariConfig.setIdleTimeout(props.getHikari().getIdleTimeout());
            hikariConfig.setMaxLifetime(props.getHikari().getMaxLifetime());

            HikariDataSource dataSource = new HikariDataSource(hikariConfig);
            JdbcTemplate template = new JdbcTemplate(dataSource);
            template.setQueryTimeout((int) (props.getHikari().getQueryTimeout() / 1000));

            registry.register(key, template);
        });

        return registry;
    }
}
```

### 4.4 SecurityConfig.java

```java
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   TrackedJobsProperties properties) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/actuator/health", "/actuator/info").permitAll()
                .anyRequest().authenticated()
            )
            .httpBasic(Customizer.withDefaults())
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            );
        return http.build();
    }

    @Bean
    public UserDetailsService userDetailsService(TrackedJobsProperties properties) {
        List<UserDetails> users = properties.getSecurity().getUsers().stream()
            .map(u -> User.withDefaultPasswordEncoder()
                .username(u.getUsername())
                .password(u.getPassword())
                .roles(u.getRoles())
                .build())
            .toList();
        return new InMemoryUserDetailsManager(users);
    }
}
```

### 4.5 WebConfig.java

```java
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
            .allowedOrigins("${tracking.cors.allowed-origins:http://localhost:4200}")
            .allowedMethods("GET", "OPTIONS")
            .allowedHeaders("*")
            .allowCredentials(true);
    }
}
```

---

## 5. Models de Domínio

### 5.1 TrackedJob.java

```java
public class TrackedJob {
    private String key;
    private String jobName;
    private String displayName;
    private String description;
    private String datasourceKey;
    private String tablePrefix;          // ex: "BATCH_" ou "MYAPP_BATCH_"
    private int stuckThresholdMinutes;   // padrão: 60
    private int maxPeriodDays;           // padrão: 31
    private boolean enabled;
}
```

### 5.2 TrackedDatasource.java

```java
public class TrackedDatasource {
    private String key;
    private String url;
    // username e password nunca expostos
}
```

### 5.3 NormalizedStatus.java

```java
public enum NormalizedStatus {
    SUCCESS,
    ERROR,
    RUNNING,
    STOPPED,
    ABANDONED,
    UNKNOWN,
    NO_EXECUTION;

    public static NormalizedStatus fromBatchStatus(String batchStatus) {
        if (batchStatus == null) return UNKNOWN;
        return switch (batchStatus.toUpperCase()) {
            case "COMPLETED"          -> SUCCESS;
            case "FAILED"             -> ERROR;
            case "STARTED",
                 "STARTING",
                 "STOPPING"           -> RUNNING;
            case "STOPPED"            -> STOPPED;
            case "ABANDONED"          -> ABANDONED;
            default                   -> UNKNOWN;
        };
    }
}
```

---

## 6. DTOs

Todos os DTOs de resposta são Java records (imutáveis). DTOs de request são classes com validação via Bean Validation.

### 6.1 Request DTOs

```java
// ExecutionFilterRequest.java
public class ExecutionFilterRequest {
    @NotBlank
    private String jobKey;

    @NotNull
    private LocalDate startDate;

    @NotNull
    private LocalDate endDate;

    @Min(0)
    private int page = 0;

    @Min(1) @Max(100)
    private int size = 20;
}
```

```java
// SummaryRequest.java
public class SummaryRequest {
    @NotNull
    private LocalDate date;

    private List<String> jobs; // null = todos os jobs ativos
}
```

### 6.2 Response DTOs

```java
// JobDto.java
public record JobDto(
    String key,
    String jobName,
    String displayName,
    String description,
    boolean enabled
) {}

// JobExecutionDto.java  — item da listagem (exitMessage truncado em 500 chars)
public record JobExecutionDto(
    Long jobExecutionId,
    Long jobInstanceId,
    String jobName,
    String displayName,
    String status,
    String normalizedStatus,
    String exitCode,
    String exitMessage,
    LocalDateTime createTime,
    LocalDateTime startTime,
    LocalDateTime endTime,
    Long durationSeconds,
    LocalDateTime lastUpdated,
    boolean possibleStuck
) {}

// ExecutionDetailDto.java  — detalhe completo com steps e exitMessage completo
public record ExecutionDetailDto(
    Long jobExecutionId,
    Long jobInstanceId,
    String jobName,
    String displayName,
    String status,
    String normalizedStatus,
    String exitCode,
    String exitMessage,
    LocalDateTime createTime,
    LocalDateTime startTime,
    LocalDateTime endTime,
    Long durationSeconds,
    LocalDateTime lastUpdated,
    boolean possibleStuck,
    List<StepExecutionDto> steps
) {}

// StepExecutionDto.java
public record StepExecutionDto(
    Long stepExecutionId,
    String stepName,
    String status,
    String normalizedStatus,
    String exitCode,
    String exitMessage,
    int readCount,
    int writeCount,
    int commitCount,
    int rollbackCount,
    int readSkipCount,
    int processSkipCount,
    int writeSkipCount,
    int filterCount,
    LocalDateTime startTime,
    LocalDateTime endTime,
    Long durationSeconds
) {}

// PagedResponse.java  — wrapper genérico de paginação
public record PagedResponse<T>(
    List<T> content,
    int page,
    int size,
    long totalElements
) {}

// DatasourceHealthDto.java
public record DatasourceHealthDto(
    String datasourceKey,
    String status,     // "UP" ou "DOWN"
    String error       // null quando UP
) {}

// JobSummaryDto.java  — item do resumo diário
public record JobSummaryDto(
    String jobKey,
    String displayName,
    Long lastExecutionId,
    String status,
    String normalizedStatus,
    LocalDateTime startTime,
    LocalDateTime endTime,
    Long durationSeconds,
    boolean possibleStuck,
    boolean datasourceAvailable,
    int executionCount
) {}

// ApiErrorDto.java  — resposta padronizada de erro
public record ApiErrorDto(
    LocalDateTime timestamp,
    int status,
    String error,
    String message,
    String path
) {}
```

---

## 7. Controllers

### 7.1 JobController.java

```
GET  /api/tracking/jobs
     → 200 List<JobDto>
```

```java
@RestController
@RequestMapping("/api/tracking/jobs")
public class JobController {

    private final JobService jobService;

    @GetMapping
    public ResponseEntity<List<JobDto>> listJobs() {
        return ResponseEntity.ok(jobService.listActiveJobs());
    }
}
```

### 7.2 ExecutionController.java

```
GET  /api/tracking/jobs/{jobKey}/executions
     ?startDate=yyyy-MM-dd &endDate=yyyy-MM-dd &page=0 &size=20
     → 200 PagedResponse<JobExecutionDto>

GET  /api/tracking/jobs/{jobKey}/executions/{jobExecutionId}
     → 200 ExecutionDetailDto

GET  /api/tracking/jobs/{jobKey}/executions/{jobExecutionId}/steps
     → 200 List<StepExecutionDto>
```

```java
@RestController
@RequestMapping("/api/tracking/jobs/{jobKey}/executions")
public class ExecutionController {

    private final TrackingService trackingService;

    @GetMapping
    public ResponseEntity<PagedResponse<JobExecutionDto>> listExecutions(
        @PathVariable String jobKey,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @RequestParam(defaultValue = "0") @Min(0) int page,
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return ResponseEntity.ok(
            trackingService.listExecutions(jobKey, startDate, endDate, page, size)
        );
    }

    @GetMapping("/{jobExecutionId}")
    public ResponseEntity<ExecutionDetailDto> getDetail(
        @PathVariable String jobKey,
        @PathVariable Long jobExecutionId
    ) {
        return ResponseEntity.ok(
            trackingService.getExecutionDetail(jobKey, jobExecutionId)
        );
    }

    @GetMapping("/{jobExecutionId}/steps")
    public ResponseEntity<List<StepExecutionDto>> listSteps(
        @PathVariable String jobKey,
        @PathVariable Long jobExecutionId
    ) {
        return ResponseEntity.ok(
            trackingService.listSteps(jobKey, jobExecutionId)
        );
    }
}
```

### 7.3 SummaryController.java

```
GET  /api/tracking/summary
     ?date=yyyy-MM-dd &jobs=key1,key2
     → 200 List<JobSummaryDto>
```

```java
@RestController
@RequestMapping("/api/tracking/summary")
public class SummaryController {

    private final SummaryService summaryService;

    @GetMapping
    public ResponseEntity<List<JobSummaryDto>> getSummary(
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
        @RequestParam(required = false) List<String> jobs
    ) {
        return ResponseEntity.ok(summaryService.getSummary(date, jobs));
    }
}
```

### 7.4 HealthController.java

```
GET  /api/tracking/health/datasources
     → 200 List<DatasourceHealthDto>
```

```java
@RestController
@RequestMapping("/api/tracking/health")
public class HealthController {

    private final HealthService healthService;

    @GetMapping("/datasources")
    public ResponseEntity<List<DatasourceHealthDto>> checkDatasources() {
        return ResponseEntity.ok(healthService.checkAll());
    }
}
```

---

## 8. Services

### 8.1 JobService.java

```java
@Service
public class JobService {

    // Carregado uma vez no startup a partir de TrackedJobsProperties
    private final Map<String, TrackedJob> jobsByKey;

    public JobService(TrackedJobsProperties properties) {
        // converte JobProperties → TrackedJob e indexa por key
    }

    /** Retorna todos os jobs com enabled=true */
    public List<JobDto> listActiveJobs() { ... }

    /** Retorna o job pela chave ou lança JobNotFoundException */
    public TrackedJob findByKey(String key) { ... }

    /** Verifica se a chave existe e está habilitada */
    public boolean isEnabled(String key) { ... }
}
```

### 8.2 StatusMapper.java

```java
@Component
public class StatusMapper {

    private static final int EXIT_MESSAGE_MAX_LENGTH = 500;

    /** Converte status Spring Batch para NormalizedStatus */
    public NormalizedStatus normalize(String batchStatus) {
        return NormalizedStatus.fromBatchStatus(batchStatus);
    }

    /**
     * Retorna true se o job está STARTED, sem END_TIME,
     * e a duração atual excede o threshold configurado.
     */
    public boolean isPossibleStuck(String status,
                                   LocalDateTime startTime,
                                   LocalDateTime endTime,
                                   int thresholdMinutes) { ... }

    /**
     * Calcula duração em segundos.
     * Se endTime for nulo (job em execução), usa LocalDateTime.now().
     */
    public Long calculateDurationSeconds(LocalDateTime startTime,
                                         LocalDateTime endTime) { ... }

    /** Trunca exitMessage para uso na listagem */
    public String truncateExitMessage(String exitMessage) {
        if (exitMessage == null || exitMessage.length() <= EXIT_MESSAGE_MAX_LENGTH) {
            return exitMessage;
        }
        return exitMessage.substring(0, EXIT_MESSAGE_MAX_LENGTH) + "...";
    }
}
```

### 8.3 TrackingService.java

```java
@Service
public class TrackingService {

    private final JobService jobService;
    private final DataSourceRegistry registry;
    private final JobExecutionRepository executionRepo;
    private final StepExecutionRepository stepRepo;
    private final StatusMapper statusMapper;

    /**
     * Lista execuções paginadas de um job em um período.
     * Valida: jobKey, período máximo, endDate >= startDate.
     * Converte endDate para endDate+1 internamente.
     */
    public PagedResponse<JobExecutionDto> listExecutions(
        String jobKey, LocalDate startDate, LocalDate endDate, int page, int size
    ) { ... }

    /**
     * Retorna detalhe de uma execução com seus steps.
     * Valida que jobExecutionId pertence ao jobKey informado (IDOR).
     */
    public ExecutionDetailDto getExecutionDetail(String jobKey, Long jobExecutionId) { ... }

    /**
     * Retorna steps de uma execução.
     * Valida ownership igual ao getExecutionDetail.
     */
    public List<StepExecutionDto> listSteps(String jobKey, Long jobExecutionId) { ... }

    private void validateDateRange(LocalDate startDate, LocalDate endDate, int maxPeriodDays) {
        if (endDate.isBefore(startDate)) {
            throw new InvalidDateRangeException("endDate deve ser >= startDate");
        }
        long days = ChronoUnit.DAYS.between(startDate, endDate);
        if (days > maxPeriodDays) {
            throw new InvalidDateRangeException(
                "Período máximo permitido é de " + maxPeriodDays + " dias para este job"
            );
        }
    }
}
```

### 8.4 SummaryService.java

```java
@Service
public class SummaryService {

    private final JobService jobService;
    private final DataSourceRegistry registry;
    private final JobExecutionRepository executionRepo;
    private final StatusMapper statusMapper;

    /**
     * Retorna resumo do dia para cada job listado.
     * Se jobs for null/vazio, retorna todos os jobs ativos.
     * Se datasource estiver indisponível, retorna datasourceAvailable=false sem falhar os demais.
     */
    public List<JobSummaryDto> getSummary(LocalDate date, List<String> jobKeys) { ... }
}
```

### 8.5 HealthService.java

```java
@Service
public class HealthService {

    private final DataSourceRegistry registry;
    private final TrackedJobsProperties properties;

    /**
     * Testa conectividade de todos os datasources configurados com SELECT 1.
     * Cada datasource é testado independentemente.
     */
    public List<DatasourceHealthDto> checkAll() { ... }

    private DatasourceHealthDto check(String key, JdbcTemplate template) {
        try {
            template.queryForObject("SELECT 1", Integer.class);
            return new DatasourceHealthDto(key, "UP", null);
        } catch (Exception e) {
            return new DatasourceHealthDto(key, "DOWN", e.getMessage());
        }
    }
}
```

---

## 9. Repositories

Os repositories não são `@Autowired` com um JdbcTemplate fixo. Recebem o `JdbcTemplate` como parâmetro de cada método, resolvido pelo service a partir do `DataSourceRegistry`. Isso permite que um único repository sirva qualquer datasource.

O `tablePrefix` também é passado como parâmetro para compor dinamicamente os nomes das tabelas.

### 9.1 JobExecutionRepository.java

```java
@Repository
public class JobExecutionRepository {

    /**
     * Lista execuções paginadas.
     * startDate inclusivo, endDate exclusivo (já convertido pelo service).
     */
    public List<JobExecutionRow> findByJobNameAndPeriod(
        JdbcTemplate jdbcTemplate,
        String tablePrefix,
        String jobName,
        LocalDateTime startDateTime,
        LocalDateTime endDateTime,
        int offset,
        int limit
    ) {
        String sql = """
            SELECT
                ji.JOB_INSTANCE_ID,
                ji.JOB_NAME,
                je.JOB_EXECUTION_ID,
                je.STATUS,
                je.EXIT_CODE,
                je.EXIT_MESSAGE,
                je.CREATE_TIME,
                je.START_TIME,
                je.END_TIME,
                je.LAST_UPDATED
            FROM %1$sBATCH_JOB_INSTANCE ji
            JOIN %1$sBATCH_JOB_EXECUTION je ON je.JOB_INSTANCE_ID = ji.JOB_INSTANCE_ID
            WHERE ji.JOB_NAME = ?
              AND je.CREATE_TIME >= ?
              AND je.CREATE_TIME < ?
            ORDER BY je.CREATE_TIME DESC
            LIMIT ? OFFSET ?
            """.formatted(tablePrefix);
        // mapeia para JobExecutionRow
    }

    /** Count para paginação */
    public int countByJobNameAndPeriod(
        JdbcTemplate jdbcTemplate,
        String tablePrefix,
        String jobName,
        LocalDateTime startDateTime,
        LocalDateTime endDateTime
    ) { ... }

    /**
     * Busca execução por ID e jobName.
     * Retorna Optional.empty() se não pertencer ao job (proteção IDOR).
     */
    public Optional<JobExecutionRow> findByIdAndJobName(
        JdbcTemplate jdbcTemplate,
        String tablePrefix,
        Long jobExecutionId,
        String jobName
    ) { ... }

    /**
     * Última execução de um job em uma data (para o resumo diário).
     */
    public Optional<JobExecutionRow> findLastByJobNameAndDate(
        JdbcTemplate jdbcTemplate,
        String tablePrefix,
        String jobName,
        LocalDateTime startDateTime,
        LocalDateTime endDateTime
    ) { ... }

    /**
     * Contagem de execuções em uma data (para executionCount no resumo).
     */
    public int countByJobNameAndDate(
        JdbcTemplate jdbcTemplate,
        String tablePrefix,
        String jobName,
        LocalDateTime startDateTime,
        LocalDateTime endDateTime
    ) { ... }
}
```

**JobExecutionRow** — objeto interno de mapeamento JDBC (não exposto na API):

```java
// Objeto interno, não é DTO
class JobExecutionRow {
    Long jobExecutionId;
    Long jobInstanceId;
    String jobName;
    String status;
    String exitCode;
    String exitMessage;
    LocalDateTime createTime;
    LocalDateTime startTime;
    LocalDateTime endTime;
    LocalDateTime lastUpdated;
}
```

### 9.2 StepExecutionRepository.java

```java
@Repository
public class StepExecutionRepository {

    public List<StepExecutionRow> findByJobExecutionId(
        JdbcTemplate jdbcTemplate,
        String tablePrefix,
        Long jobExecutionId
    ) {
        String sql = """
            SELECT
                se.STEP_EXECUTION_ID,
                se.JOB_EXECUTION_ID,
                se.STEP_NAME,
                se.STATUS,
                se.EXIT_CODE,
                se.EXIT_MESSAGE,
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
                se.LAST_UPDATED
            FROM %1$sBATCH_STEP_EXECUTION se
            WHERE se.JOB_EXECUTION_ID = ?
            ORDER BY se.START_TIME ASC
            """.formatted(tablePrefix);
        // mapeia para StepExecutionRow
    }
}
```

### 9.3 Tratamento de tablePrefix

O `tablePrefix` é passado via `String.formatted()` para compor o nome da tabela. Valores possíveis:

| tablePrefix config | Tabela resultante               |
|-------------------|---------------------------------|
| `BATCH_`          | `BATCH_JOB_EXECUTION`           |
| `APP1_BATCH_`     | `APP1_BATCH_JOB_EXECUTION`      |
| `` (vazio)        | `JOB_EXECUTION`                 |

O `tablePrefix` vem da config do job — nunca de input do usuário — eliminando risco de SQL injection nesse ponto.

---

## 10. Tratamento de Erros

### 10.1 Hierarquia de exceptions

```
RuntimeException
└── TrackingException (base)
    ├── JobNotFoundException          → 404
    ├── DatasourceUnavailableException → 503
    ├── InvalidDateRangeException     → 400
    └── TrackingQueryException        → 500
```

### 10.2 GlobalExceptionHandler.java

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(JobNotFoundException.class)
    public ResponseEntity<ApiErrorDto> handleJobNotFound(
        JobNotFoundException ex, HttpServletRequest request
    ) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(buildError(404, "Not Found", ex.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(DatasourceUnavailableException.class)
    public ResponseEntity<ApiErrorDto> handleDatasourceUnavailable(
        DatasourceUnavailableException ex, HttpServletRequest request
    ) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(buildError(503, "Service Unavailable", ex.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(InvalidDateRangeException.class)
    public ResponseEntity<ApiErrorDto> handleInvalidDateRange(
        InvalidDateRangeException ex, HttpServletRequest request
    ) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(buildError(400, "Bad Request", ex.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorDto> handleGeneric(
        Exception ex, HttpServletRequest request
    ) {
        // loga o erro completo internamente, nunca expõe stack trace
        log.error("Erro inesperado: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(buildError(500, "Internal Server Error", "Erro interno na consulta", request.getRequestURI()));
    }

    private ApiErrorDto buildError(int status, String error, String message, String path) {
        return new ApiErrorDto(LocalDateTime.now(), status, error, message, path);
    }
}
```

---

## 11. Estrutura Angular

### 11.1 Tecnologias

| Item | Escolha |
|------|---------|
| Framework | Angular 20 |
| Componentes | Standalone (sem NgModule) |
| UI | Angular Material |
| Estado local | Signals (`signal`, `computed`, `effect`) |
| Estado global | Nenhum (sem NgRx) |
| HTTP | `HttpClient` com `withInterceptors` |
| Roteamento | `provideRouter` com `loadComponent` (lazy) |

### 11.2 Estrutura de diretórios

```
frontend/src/
├── main.ts
├── styles.scss
├── app/
│   ├── app.config.ts          ← bootstrapApplication, providers
│   ├── app.routes.ts          ← rotas da aplicação
│   ├── app.component.ts       ← shell com toolbar + router-outlet
│   │
│   ├── core/
│   │   ├── models/
│   │   │   ├── job.model.ts
│   │   │   ├── execution.model.ts
│   │   │   └── step.model.ts
│   │   ├── services/
│   │   │   ├── job.service.ts
│   │   │   ├── execution.service.ts
│   │   │   ├── summary.service.ts
│   │   │   └── health.service.ts
│   │   └── interceptors/
│   │       └── auth.interceptor.ts    ← HTTP Basic header
│   │
│   ├── features/
│   │   ├── executions/
│   │   │   ├── execution-filter/
│   │   │   │   ├── execution-filter.component.ts
│   │   │   │   └── execution-filter.component.html
│   │   │   ├── execution-list/
│   │   │   │   ├── execution-list.component.ts
│   │   │   │   └── execution-list.component.html
│   │   │   └── execution-detail/
│   │   │       ├── execution-detail.component.ts
│   │   │       └── execution-detail.component.html
│   │   └── summary/
│   │       ├── summary.component.ts
│   │       └── summary.component.html
│   │
│   └── shared/
│       ├── components/
│       │   └── status-badge/
│       │       ├── status-badge.component.ts
│       │       └── status-badge.component.html
│       └── pipes/
│           └── duration.pipe.ts
│
└── environments/
    ├── environment.ts
    └── environment.prod.ts
```

### 11.3 app.config.ts

```typescript
export const appConfig: ApplicationConfig = {
  providers: [
    provideRouter(routes, withComponentInputBinding()),
    provideHttpClient(withInterceptors([authInterceptor])),
    provideAnimationsAsync(),
  ]
};
```

### 11.4 app.routes.ts

```typescript
export const routes: Routes = [
  { path: '', redirectTo: 'summary', pathMatch: 'full' },
  {
    path: 'summary',
    loadComponent: () =>
      import('./features/summary/summary.component').then(m => m.SummaryComponent)
  },
  {
    path: 'executions',
    loadComponent: () =>
      import('./features/executions/execution-list/execution-list.component')
        .then(m => m.ExecutionListComponent)
  },
  {
    path: 'executions/:jobKey/:jobExecutionId',
    loadComponent: () =>
      import('./features/executions/execution-detail/execution-detail.component')
        .then(m => m.ExecutionDetailComponent)
  }
];
```

### 11.5 Models TypeScript

```typescript
// job.model.ts
export interface Job {
  key: string;
  jobName: string;
  displayName: string;
  description?: string;
  enabled: boolean;
}

// execution.model.ts
export type NormalizedStatus =
  | 'SUCCESS' | 'ERROR' | 'RUNNING'
  | 'STOPPED' | 'ABANDONED' | 'UNKNOWN' | 'NO_EXECUTION';

export interface JobExecution {
  jobExecutionId: number;
  jobInstanceId: number;
  jobName: string;
  displayName: string;
  status: string;
  normalizedStatus: NormalizedStatus;
  exitCode: string;
  exitMessage: string;
  createTime: string;
  startTime: string;
  endTime: string | null;
  durationSeconds: number | null;
  lastUpdated: string;
  possibleStuck: boolean;
}

export interface ExecutionDetail extends JobExecution {
  steps: StepExecution[];
}

export interface PagedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
}

// step.model.ts
export interface StepExecution {
  stepExecutionId: number;
  stepName: string;
  status: string;
  normalizedStatus: NormalizedStatus;
  exitCode: string;
  exitMessage: string;
  readCount: number;
  writeCount: number;
  commitCount: number;
  rollbackCount: number;
  readSkipCount: number;
  processSkipCount: number;
  writeSkipCount: number;
  filterCount: number;
  startTime: string;
  endTime: string | null;
  durationSeconds: number | null;
}

// summary.model.ts
export interface JobSummary {
  jobKey: string;
  displayName: string;
  lastExecutionId: number | null;
  status: string | null;
  normalizedStatus: NormalizedStatus;
  startTime: string | null;
  endTime: string | null;
  durationSeconds: number | null;
  possibleStuck: boolean;
  datasourceAvailable: boolean;
  executionCount: number;
}
```

### 11.6 Services Angular

```typescript
// execution.service.ts
@Injectable({ providedIn: 'root' })
export class ExecutionService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/api/tracking`;

  listExecutions(
    jobKey: string,
    startDate: string,
    endDate: string,
    page = 0,
    size = 20
  ): Observable<PagedResponse<JobExecution>> { ... }

  getDetail(jobKey: string, jobExecutionId: number): Observable<ExecutionDetail> { ... }

  listSteps(jobKey: string, jobExecutionId: number): Observable<StepExecution[]> { ... }
}
```

### 11.7 auth.interceptor.ts

```typescript
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const credentials = btoa(`${environment.apiUser}:${environment.apiPass}`);
  const authReq = req.clone({
    headers: req.headers.set('Authorization', `Basic ${credentials}`)
  });
  return next(authReq);
};
```

### 11.8 Uso de Signals nos componentes

```typescript
// execution-list.component.ts (exemplo)
@Component({ standalone: true, ... })
export class ExecutionListComponent {
  private executionService = inject(ExecutionService);

  // estado local com signals
  selectedJob = signal<string | null>(null);
  startDate    = signal<string>('');
  endDate      = signal<string>('');
  isLoading    = signal(false);
  executions   = signal<PagedResponse<JobExecution> | null>(null);
  error        = signal<string | null>(null);

  // computed automaticamente derivado
  hasData = computed(() => (this.executions()?.content.length ?? 0) > 0);

  search() {
    this.isLoading.set(true);
    this.executionService
      .listExecutions(this.selectedJob()!, this.startDate(), this.endDate())
      .subscribe({
        next: result => { this.executions.set(result); this.isLoading.set(false); },
        error: err   => { this.error.set(err.message); this.isLoading.set(false); }
      });
  }
}
```

### 11.9 status-badge.component.ts

Componente reutilizável que mapeia `NormalizedStatus` para cor Angular Material:

```typescript
@Component({
  standalone: true,
  selector: 'app-status-badge',
  template: `<mat-chip [class]="statusClass()">{{ label() }}</mat-chip>`
})
export class StatusBadgeComponent {
  status = input.required<NormalizedStatus>();

  statusClass = computed(() => `status-${this.status().toLowerCase()}`);
  label       = computed(() => STATUS_LABELS[this.status()] ?? this.status());
}
```

Mapeamento de cores via SCSS:
```scss
.status-success   { background-color: #2e7d32; color: white; }
.status-error     { background-color: #c62828; color: white; }
.status-running   { background-color: #1565c0; color: white; }
.status-stopped   { background-color: #e65100; color: white; }
.status-abandoned { background-color: #6a1a4c; color: white; }
.status-unknown   { background-color: #546e7a; color: white; }
.status-no_execution { background-color: #9e9e9e; color: white; }
```

---

## 12. Docker Compose

```yaml
# docker-compose.yml
services:
  mysql-customer:
    image: mysql:8.0
    environment:
      MYSQL_ROOT_PASSWORD: root
      MYSQL_DATABASE: customer_batch
      MYSQL_USER: tracking_user
      MYSQL_PASSWORD: tracking_pass
    ports:
      - "3307:3306"
    volumes:
      - ./docker/init/01-customer-batch-schema.sql:/docker-entrypoint-initdb.d/init.sql

  mysql-invoice:
    image: mysql:8.0
    environment:
      MYSQL_ROOT_PASSWORD: root
      MYSQL_DATABASE: invoice_batch
      MYSQL_USER: tracking_user
      MYSQL_PASSWORD: tracking_pass
    ports:
      - "3308:3306"
    volumes:
      - ./docker/init/02-invoice-batch-schema.sql:/docker-entrypoint-initdb.d/init.sql
```

---

## 13. Estratégia de Expansão para Novos Jobs

### 13.1 Para adicionar um novo job

Apenas duas alterações em `application.yml` — **sem modificação de código**:

**Passo 1:** Adicionar o datasource (se for uma base nova):

```yaml
tracking:
  datasources:
    shipping:                              # nova chave
      url: ${SHIPPING_DB_URL}
      username: ${SHIPPING_DB_USER}
      password: ${SHIPPING_DB_PASS}
      hikari:
        pool-name: shipping-pool
        maximum-pool-size: 5
        ...
```

**Passo 2:** Adicionar o job apontando para o datasource:

```yaml
tracking:
  jobs:
    - key: process-shipments              # nova chave única
      job-name: processShipmentsJob       # nome técnico no Spring Batch
      display-name: Processamento de Envios
      description: Processa envios pendentes
      datasource-key: shipping            # referencia o datasource acima
      table-prefix: BATCH_
      stuck-threshold-minutes: 30
      max-period-days: 14
      enabled: true
```

**Passo 3:** Reiniciar a aplicação.

O `DataSourceConfig` cria automaticamente o `HikariDataSource` e o `JdbcTemplate` para `shipping` na inicialização. O `JobService` indexa o novo job. Os endpoints passam a responder para `jobKey=process-shipments` imediatamente.

### 13.2 Jobs no mesmo datasource

Se um novo job compartilha um datasource já existente, **somente o Passo 2 é necessário**:

```yaml
tracking:
  jobs:
    - key: archive-customers             # segundo job no mesmo datasource
      job-name: archiveCustomersJob
      datasource-key: customer           # datasource já configurado
      table-prefix: BATCH_
      enabled: true
```

### 13.3 Jobs com tablePrefix diferente

Se a base tem as tabelas Spring Batch com prefixo customizado:

```yaml
tracking:
  jobs:
    - key: legacy-import
      job-name: legacyImportJob
      datasource-key: legacy
      table-prefix: APP_BATCH_           # tabelas: APP_BATCH_JOB_EXECUTION, etc.
      enabled: true
```

### 13.4 Validações automáticas no startup

O `DataSourceConfig` lança `IllegalStateException` se:
- Um job referencia um `datasourceKey` não configurado em `tracking.datasources`.
- Um job não tem `key`, `jobName` ou `datasourceKey` preenchidos.

Isso evita que a aplicação suba com configuração incorreta.

### 13.5 Desativar um job sem remover

```yaml
tracking:
  jobs:
    - key: old-job
      enabled: false     # não aparece no GET /api/tracking/jobs, não aceita consultas
```

---

## 14. Testes

### 14.1 Cobertura esperada

| Classe | Tipo | Framework |
|--------|------|-----------|
| `StatusMapper` | Unitário | JUnit 5 |
| `JobService` | Unitário | JUnit 5 + Mockito |
| `TrackingService` | Unitário | JUnit 5 + Mockito |
| `SummaryService` | Unitário | JUnit 5 + Mockito |
| `JobController` | Controller | MockMvc + Spring Security Test |
| `ExecutionController` | Controller | MockMvc + Spring Security Test |
| `SummaryController` | Controller | MockMvc + Spring Security Test |
| `JobExecutionRepository` | Integração futura | Testcontainers + MySQL |

### 14.2 Cenários críticos de teste

- `StatusMapper`: todos os valores de `NormalizedStatus`, `possibleStuck` true/false, `durationSeconds` com `endTime` nulo.
- `TrackingService`: período acima do limite (`InvalidDateRangeException`), `jobKey` inválido (`JobNotFoundException`), `jobExecutionId` de outro job (retorno vazio → 404).
- Controllers: requisição sem autenticação → 401, com autenticação → 200, parâmetros inválidos → 400.

---

## 15. Fluxo de dados — exemplo ponta a ponta

```
1. Usuário seleciona "Importação de Clientes" + período 2026-06-01 a 2026-06-01

2. Frontend → GET /api/tracking/jobs/import-customers/executions
             ?startDate=2026-06-01&endDate=2026-06-01&page=0&size=20
             Authorization: Basic <credentials>

3. SecurityConfig valida credenciais → OK

4. ExecutionController recebe a request

5. TrackingService.listExecutions("import-customers", 2026-06-01, 2026-06-01, 0, 20)
   ├── JobService.findByKey("import-customers") → TrackedJob{datasourceKey="customer", tablePrefix="BATCH_", maxPeriodDays=31, stuckThresholdMinutes=60}
   ├── validateDateRange(startDate, endDate, 31) → OK
   ├── endDateTime = 2026-06-02T00:00:00 (endDate + 1 dia, timezone SP)
   ├── DataSourceRegistry.get("customer") → JdbcTemplate (customer-pool)
   └── JobExecutionRepository.findByJobNameAndPeriod(template, "BATCH_", "importCustomersJob", ...)

6. Repository executa:
   SELECT ... FROM BATCH_JOB_INSTANCE ji
   JOIN BATCH_JOB_EXECUTION je ...
   WHERE ji.JOB_NAME = 'importCustomersJob'
     AND je.CREATE_TIME >= '2026-06-01 00:00:00'
     AND je.CREATE_TIME < '2026-06-02 00:00:00'
   ORDER BY je.CREATE_TIME DESC LIMIT 20 OFFSET 0

7. TrackingService mapeia JobExecutionRow → JobExecutionDto
   ├── StatusMapper.normalize("FAILED") → NormalizedStatus.ERROR
   ├── StatusMapper.calculateDurationSeconds(startTime, null) → now() - startTime (se em execução)
   ├── StatusMapper.isPossibleStuck("STARTED", startTime, null, 60) → true/false
   └── StatusMapper.truncateExitMessage(fullMessage) → primeiros 500 chars

8. Retorna PagedResponse<JobExecutionDto> → 200 OK
```
