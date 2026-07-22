package com.example.tracking.config;

import com.example.tracking.datasource.DataSourceRegistry;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import java.util.Set;
import java.util.stream.Collectors;

@Configuration
public class DataSourceConfig {

    @Bean
    public DataSourceRegistry dataSourceRegistry(TrackedJobsProperties properties) {
        validateJobDatasourceKeys(properties);

        DataSourceRegistry registry = new DataSourceRegistry();

        properties.getDatasources().forEach((key, dsProps) -> {
            HikariConfig hikariConfig = new HikariConfig();
            hikariConfig.setPoolName(key + "-pool");
            hikariConfig.setJdbcUrl(dsProps.getUrl());
            hikariConfig.setUsername(dsProps.getUsername());
            hikariConfig.setPassword(dsProps.getPassword());
            hikariConfig.setMaximumPoolSize(dsProps.getHikari().getMaximumPoolSize());
            hikariConfig.setMinimumIdle(dsProps.getHikari().getMinimumIdle());
            hikariConfig.setConnectionTimeout(dsProps.getHikari().getConnectionTimeout());
            hikariConfig.setIdleTimeout(dsProps.getHikari().getIdleTimeout());
            hikariConfig.setMaxLifetime(dsProps.getHikari().getMaxLifetime());

            HikariDataSource dataSource = new HikariDataSource(hikariConfig);
            NamedParameterJdbcTemplate template = new NamedParameterJdbcTemplate(dataSource);
            template.getJdbcTemplate().setQueryTimeout(dsProps.getHikari().getQueryTimeoutSeconds());

            registry.register(key, template);
        });

        return registry;
    }

    private void validateJobDatasourceKeys(TrackedJobsProperties properties) {
        Set<String> configuredKeys = properties.getDatasources().keySet();
        properties.getJobs().forEach(job -> {
            if (!configuredKeys.contains(job.getDatasourceKey())) {
                throw new IllegalStateException(
                        "Job '" + job.getKey() + "' referencia datasource '" + job.getDatasourceKey()
                        + "' que não está configurado em tracking.datasources. "
                        + "Datasources disponíveis: " + configuredKeys
                );
            }
        });
    }
}
