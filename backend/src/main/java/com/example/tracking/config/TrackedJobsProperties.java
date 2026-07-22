package com.example.tracking.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@ConfigurationProperties(prefix = "tracking")
@Validated
public class TrackedJobsProperties {

    @Valid
    private List<JobProperties> jobs = new ArrayList<>();

    @Valid
    private Map<String, DatasourceProperties> datasources = new LinkedHashMap<>();

    @Valid
    private SecurityProperties security = new SecurityProperties();

    @Valid
    private CorsProperties cors = new CorsProperties();

    public List<JobProperties> getJobs() { return jobs; }
    public void setJobs(List<JobProperties> jobs) { this.jobs = jobs; }

    public Map<String, DatasourceProperties> getDatasources() { return datasources; }
    public void setDatasources(Map<String, DatasourceProperties> datasources) { this.datasources = datasources; }

    public SecurityProperties getSecurity() { return security; }
    public void setSecurity(SecurityProperties security) { this.security = security; }

    public CorsProperties getCors() { return cors; }
    public void setCors(CorsProperties cors) { this.cors = cors; }

    // -------------------------------------------------------------------------

    public static class JobProperties {
        @NotBlank
        private String key;
        @NotBlank
        private String jobName;
        @NotBlank
        private String displayName;
        private String description;
        @NotBlank
        private String datasourceKey;
        private String tablePrefix = "BATCH_";
        private int stuckThresholdMinutes = 60;
        private int maxPeriodDays = 31;
        private boolean enabled = true;

        public String getKey() { return key; }
        public void setKey(String key) { this.key = key; }
        public String getJobName() { return jobName; }
        public void setJobName(String jobName) { this.jobName = jobName; }
        public String getDisplayName() { return displayName; }
        public void setDisplayName(String displayName) { this.displayName = displayName; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getDatasourceKey() { return datasourceKey; }
        public void setDatasourceKey(String datasourceKey) { this.datasourceKey = datasourceKey; }
        public String getTablePrefix() { return tablePrefix; }
        public void setTablePrefix(String tablePrefix) { this.tablePrefix = tablePrefix; }
        public int getStuckThresholdMinutes() { return stuckThresholdMinutes; }
        public void setStuckThresholdMinutes(int stuckThresholdMinutes) { this.stuckThresholdMinutes = stuckThresholdMinutes; }
        public int getMaxPeriodDays() { return maxPeriodDays; }
        public void setMaxPeriodDays(int maxPeriodDays) { this.maxPeriodDays = maxPeriodDays; }
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
    }

    // -------------------------------------------------------------------------

    public static class DatasourceProperties {
        @NotBlank
        private String url;
        @NotBlank
        private String username;
        @NotBlank
        private String password;

        @Valid
        private HikariProperties hikari = new HikariProperties();

        public String getUrl() { return url; }
        public void setUrl(String url) { this.url = url; }
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public HikariProperties getHikari() { return hikari; }
        public void setHikari(HikariProperties hikari) { this.hikari = hikari; }
    }

    public static class HikariProperties {
        private int maximumPoolSize = 5;
        private int minimumIdle = 1;
        private long connectionTimeout = 5000;
        private long idleTimeout = 300000;
        private long maxLifetime = 600000;
        private int queryTimeoutSeconds = 10;

        public int getMaximumPoolSize() { return maximumPoolSize; }
        public void setMaximumPoolSize(int maximumPoolSize) { this.maximumPoolSize = maximumPoolSize; }
        public int getMinimumIdle() { return minimumIdle; }
        public void setMinimumIdle(int minimumIdle) { this.minimumIdle = minimumIdle; }
        public long getConnectionTimeout() { return connectionTimeout; }
        public void setConnectionTimeout(long connectionTimeout) { this.connectionTimeout = connectionTimeout; }
        public long getIdleTimeout() { return idleTimeout; }
        public void setIdleTimeout(long idleTimeout) { this.idleTimeout = idleTimeout; }
        public long getMaxLifetime() { return maxLifetime; }
        public void setMaxLifetime(long maxLifetime) { this.maxLifetime = maxLifetime; }
        public int getQueryTimeoutSeconds() { return queryTimeoutSeconds; }
        public void setQueryTimeoutSeconds(int queryTimeoutSeconds) { this.queryTimeoutSeconds = queryTimeoutSeconds; }
    }

    // -------------------------------------------------------------------------

    public static class SecurityProperties {
        private List<UserProperties> users = new ArrayList<>();

        public List<UserProperties> getUsers() { return users; }
        public void setUsers(List<UserProperties> users) { this.users = users; }
    }

    public static class UserProperties {
        @NotBlank
        private String username;
        @NotBlank
        private String password;
        private String roles = "USER";

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public String getRoles() { return roles; }
        public void setRoles(String roles) { this.roles = roles; }
    }

    // -------------------------------------------------------------------------

    public static class CorsProperties {
        @NotNull
        private List<String> allowedOrigins = new ArrayList<>(List.of("http://localhost:4200"));

        public List<String> getAllowedOrigins() { return allowedOrigins; }
        public void setAllowedOrigins(List<String> allowedOrigins) { this.allowedOrigins = allowedOrigins; }
    }
}
