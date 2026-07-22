package com.example.tracking.controller;

import com.example.tracking.dto.response.JobDto;
import com.example.tracking.exception.GlobalExceptionHandler;
import com.example.tracking.service.JobService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class JobControllerTest {

    @Mock
    private JobService jobService;

    @InjectMocks
    private JobController controller;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void listJobs_returnsOkWithJobList() throws Exception {
        when(jobService.listActiveJobs()).thenReturn(List.of(
                new JobDto("import-customers", "importCustomersJob", "Importação de Clientes", "desc", true),
                new JobDto("process-invoices", "processInvoicesJob", "Processamento de Faturas", "desc", true)
        ));

        mockMvc.perform(get("/api/tracking/jobs").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].key").value("import-customers"))
                .andExpect(jsonPath("$[0].displayName").value("Importação de Clientes"))
                .andExpect(jsonPath("$[0].enabled").value(true));
    }

    @Test
    void listJobs_returnsEmptyArrayWhenNoJobs() throws Exception {
        when(jobService.listActiveJobs()).thenReturn(List.of());

        mockMvc.perform(get("/api/tracking/jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
