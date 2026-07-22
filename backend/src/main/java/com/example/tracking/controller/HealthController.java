package com.example.tracking.controller;

import com.example.tracking.dto.response.DatasourceHealthDto;
import com.example.tracking.service.HealthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tracking/health")
public class HealthController {

    private final HealthService healthService;

    public HealthController(HealthService healthService) {
        this.healthService = healthService;
    }

    @GetMapping("/datasources")
    public ResponseEntity<List<DatasourceHealthDto>> checkDatasources() {
        return ResponseEntity.ok(healthService.checkAll());
    }
}
