package com.example.tracking.controller;

import com.example.tracking.dto.response.ExecutionDetailDto;
import com.example.tracking.dto.response.JobExecutionDto;
import com.example.tracking.dto.response.PagedResponse;
import com.example.tracking.dto.response.StepExecutionDto;
import com.example.tracking.service.TrackingService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

// TODO: Épico 3 — endpoints funcionais após implementação de TrackingService
@RestController
@RequestMapping("/api/tracking/jobs/{jobKey}/executions")
public class ExecutionController {

    private final TrackingService trackingService;

    public ExecutionController(TrackingService trackingService) {
        this.trackingService = trackingService;
    }

    @GetMapping
    public ResponseEntity<PagedResponse<JobExecutionDto>> listExecutions(
            @PathVariable String jobKey,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(trackingService.listExecutions(jobKey, startDate, endDate, page, size));
    }

    @GetMapping("/{jobExecutionId}")
    public ResponseEntity<ExecutionDetailDto> getDetail(
            @PathVariable String jobKey,
            @PathVariable Long jobExecutionId) {
        return ResponseEntity.ok(trackingService.getExecutionDetail(jobKey, jobExecutionId));
    }

    @GetMapping("/{jobExecutionId}/steps")
    public ResponseEntity<List<StepExecutionDto>> listSteps(
            @PathVariable String jobKey,
            @PathVariable Long jobExecutionId) {
        return ResponseEntity.ok(trackingService.listSteps(jobKey, jobExecutionId));
    }
}
