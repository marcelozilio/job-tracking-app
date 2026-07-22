package com.example.tracking.dto.response;

public record DatasourceHealthDto(
        String datasourceKey,
        String status,
        String error
) {}
