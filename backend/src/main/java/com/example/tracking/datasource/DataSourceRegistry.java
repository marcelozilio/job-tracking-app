package com.example.tracking.datasource;

import com.example.tracking.exception.DatasourceUnavailableException;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class DataSourceRegistry {

    private final Map<String, NamedParameterJdbcTemplate> registry = new ConcurrentHashMap<>();

    public void register(String key, NamedParameterJdbcTemplate template) {
        registry.put(key, template);
    }

    public NamedParameterJdbcTemplate get(String key) {
        NamedParameterJdbcTemplate template = registry.get(key);
        if (template == null) {
            throw new DatasourceUnavailableException("Datasource não configurado: " + key);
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
