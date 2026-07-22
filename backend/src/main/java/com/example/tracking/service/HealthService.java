package com.example.tracking.service;

import com.example.tracking.datasource.DataSourceRegistry;
import com.example.tracking.dto.response.DatasourceHealthDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@Service
public class HealthService {

    private static final Logger log = LoggerFactory.getLogger(HealthService.class);

    private final DataSourceRegistry registry;

    public HealthService(DataSourceRegistry registry) {
        this.registry = registry;
    }

    public List<DatasourceHealthDto> checkAll() {
        return registry.keys().stream()
                .sorted()
                .map(key -> check(key, registry.get(key)))
                .toList();
    }

    private DatasourceHealthDto check(String key, NamedParameterJdbcTemplate template) {
        try {
            template.queryForObject("SELECT 1", Collections.emptyMap(), Integer.class);
            return new DatasourceHealthDto(key, "UP", null);
        } catch (Exception e) {
            log.warn("Datasource '{}' indisponível: {}", key, e.getMessage());
            return new DatasourceHealthDto(key, "DOWN", e.getMessage());
        }
    }
}
