package com.example.tracking.exception;

import com.example.tracking.dto.response.ApiErrorDto;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(JobNotFoundException.class)
    public ResponseEntity<ApiErrorDto> handleJobNotFound(JobNotFoundException ex,
                                                         HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), request.getRequestURI());
    }

    @ExceptionHandler(DatasourceUnavailableException.class)
    public ResponseEntity<ApiErrorDto> handleDatasourceUnavailable(DatasourceUnavailableException ex,
                                                                    HttpServletRequest request) {
        log.warn("Datasource indisponível: {}", ex.getMessage());
        return build(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage(), request.getRequestURI());
    }

    @ExceptionHandler(InvalidDateRangeException.class)
    public ResponseEntity<ApiErrorDto> handleInvalidDateRange(InvalidDateRangeException ex,
                                                               HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage(), request.getRequestURI());
    }

    @ExceptionHandler(TrackingQueryException.class)
    public ResponseEntity<ApiErrorDto> handleTrackingQuery(TrackingQueryException ex,
                                                            HttpServletRequest request) {
        log.error("Erro ao executar query de tracking: {}", ex.getMessage(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Erro ao consultar os dados de execução", request.getRequestURI());
    }

    @ExceptionHandler(QueryTimeoutException.class)
    public ResponseEntity<ApiErrorDto> handleQueryTimeout(QueryTimeoutException ex,
                                                           HttpServletRequest request) {
        log.warn("Timeout ao executar query em {}: {}", request.getRequestURI(), ex.getMessage());
        return build(HttpStatus.SERVICE_UNAVAILABLE, "A consulta excedeu o tempo máximo permitido. Reduza o período ou tente novamente.", request.getRequestURI());
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ApiErrorDto> handleDataAccess(DataAccessException ex,
                                                         HttpServletRequest request) {
        log.error("Erro de acesso a dados em {}: {}", request.getRequestURI(), ex.getMessage(), ex);
        return build(HttpStatus.SERVICE_UNAVAILABLE, "Erro ao acessar os dados. Verifique a disponibilidade do datasource.", request.getRequestURI());
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiErrorDto> handleMissingParam(MissingServletRequestParameterException ex,
                                                           HttpServletRequest request) {
        String message = "Parâmetro obrigatório ausente: " + ex.getParameterName();
        return build(HttpStatus.BAD_REQUEST, message, request.getRequestURI());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorDto> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
                                                           HttpServletRequest request) {
        String message = "Valor inválido para o parâmetro '" + ex.getName() + "': " + ex.getValue();
        return build(HttpStatus.BAD_REQUEST, message, request.getRequestURI());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorDto> handleGeneric(Exception ex, HttpServletRequest request) {
        log.error("Erro inesperado em {}: {}", request.getRequestURI(), ex.getMessage(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno no servidor", request.getRequestURI());
    }

    private ResponseEntity<ApiErrorDto> build(HttpStatus status, String message, String path) {
        ApiErrorDto error = new ApiErrorDto(
                LocalDateTime.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                path
        );
        return ResponseEntity.status(status).body(error);
    }
}
