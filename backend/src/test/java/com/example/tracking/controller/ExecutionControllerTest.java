package com.example.tracking.controller;

import com.example.tracking.dto.response.ExecutionDetailDto;
import com.example.tracking.dto.response.JobExecutionDto;
import com.example.tracking.dto.response.PagedResponse;
import com.example.tracking.dto.response.StepExecutionDto;
import com.example.tracking.exception.GlobalExceptionHandler;
import com.example.tracking.exception.InvalidDateRangeException;
import com.example.tracking.exception.JobNotFoundException;
import com.example.tracking.service.TrackingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class ExecutionControllerTest {

    @Mock
    private TrackingService trackingService;

    @InjectMocks
    private ExecutionController controller;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    // ---- GET /executions ----

    @Test
    void listExecutions_returnsOkWithPagedResponse() throws Exception {
        PagedResponse<JobExecutionDto> response = new PagedResponse<>(List.of(sampleExecution()), 0, 20, 1L);
        when(trackingService.listExecutions(eq("import-customers"), any(), any(), anyInt(), anyInt()))
                .thenReturn(response);

        mockMvc.perform(get("/api/tracking/jobs/import-customers/executions")
                        .param("startDate", "2026-01-01")
                        .param("endDate", "2026-01-31")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.content[0].jobExecutionId").value(1));
    }

    @Test
    void listExecutions_returns400WhenMissingStartDate() throws Exception {
        mockMvc.perform(get("/api/tracking/jobs/import-customers/executions")
                        .param("endDate", "2026-01-31"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listExecutions_returns400WhenMissingEndDate() throws Exception {
        mockMvc.perform(get("/api/tracking/jobs/import-customers/executions")
                        .param("startDate", "2026-01-01"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listExecutions_returns400WhenDateRangeInvalid() throws Exception {
        when(trackingService.listExecutions(any(), any(), any(), anyInt(), anyInt()))
                .thenThrow(new InvalidDateRangeException("endDate não pode ser anterior a startDate"));

        mockMvc.perform(get("/api/tracking/jobs/import-customers/executions")
                        .param("startDate", "2026-01-31")
                        .param("endDate", "2026-01-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("endDate não pode ser anterior a startDate"));
    }

    @Test
    void listExecutions_returns404WhenJobNotFound() throws Exception {
        when(trackingService.listExecutions(eq("unknown-job"), any(), any(), anyInt(), anyInt()))
                .thenThrow(new JobNotFoundException("Job não encontrado: unknown-job"));

        mockMvc.perform(get("/api/tracking/jobs/unknown-job/executions")
                        .param("startDate", "2026-01-01")
                        .param("endDate", "2026-01-31"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Job não encontrado: unknown-job"));
    }

    // ---- GET /executions/{id} ----

    @Test
    void getDetail_returnsOkWithExecutionDetail() throws Exception {
        when(trackingService.getExecutionDetail("import-customers", 10L))
                .thenReturn(sampleDetail());

        mockMvc.perform(get("/api/tracking/jobs/import-customers/executions/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobExecutionId").value(10))
                .andExpect(jsonPath("$.steps").isArray());
    }

    @Test
    void getDetail_returns404WhenNotFound() throws Exception {
        when(trackingService.getExecutionDetail(any(), eq(99L)))
                .thenThrow(new JobNotFoundException("Execução não encontrada: id=99"));

        mockMvc.perform(get("/api/tracking/jobs/import-customers/executions/99"))
                .andExpect(status().isNotFound());
    }

    // ---- GET /executions/{id}/steps ----

    @Test
    void listSteps_returnsOkWithStepList() throws Exception {
        when(trackingService.listSteps("import-customers", 10L)).thenReturn(List.of(sampleStep()));

        mockMvc.perform(get("/api/tracking/jobs/import-customers/executions/10/steps"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].stepExecutionId").value(1));
    }

    @Test
    void listSteps_returns404WhenExecutionNotFound() throws Exception {
        when(trackingService.listSteps(any(), eq(99L)))
                .thenThrow(new JobNotFoundException("Execução não encontrada"));

        mockMvc.perform(get("/api/tracking/jobs/import-customers/executions/99/steps"))
                .andExpect(status().isNotFound());
    }

    // ---- helpers ----

    private JobExecutionDto sampleExecution() {
        return new JobExecutionDto(1L, 1L, "importCustomersJob", "Importação de Clientes",
                "COMPLETED", "SUCCESS", "COMPLETED", null,
                LocalDateTime.now().minusMinutes(10), LocalDateTime.now().minusMinutes(9),
                LocalDateTime.now().minusMinutes(1), 480L, LocalDateTime.now(), false);
    }

    private ExecutionDetailDto sampleDetail() {
        return new ExecutionDetailDto(10L, 1L, "importCustomersJob", "Importação de Clientes",
                "COMPLETED", "SUCCESS", "COMPLETED", null,
                LocalDateTime.now().minusMinutes(10), LocalDateTime.now().minusMinutes(9),
                LocalDateTime.now().minusMinutes(1), 480L, LocalDateTime.now(), false, List.of());
    }

    private StepExecutionDto sampleStep() {
        return new StepExecutionDto(1L, "mainStep", "COMPLETED", "SUCCESS", "COMPLETED",
                null, 100L, 100L, 10L, 0L, 0L, 0L, 0L, 0L,
                LocalDateTime.now().minusMinutes(8), LocalDateTime.now().minusMinutes(2), 360L);
    }
}
