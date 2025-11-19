package com.nassau.gerenciador_de_renda.configuration;

import com.nassau.gerenciador_de_renda.api.configuration.GlobalExceptionHandler;
import com.nassau.gerenciador_de_renda.api.exceptions.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.lang.IllegalArgumentException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Testes do GlobalExceptionHandler")
class GlobalExceptionHandlerTest {

    @InjectMocks
    private GlobalExceptionHandler exceptionHandler;

    @Test
    @DisplayName("Deve tratar ResourceNotFoundException corretamente")
    void handleResourceNotFoundException_ReturnsNotFound() {
        ResourceNotFoundException exception = new ResourceNotFoundException("Recurso não encontrado");

        ResponseEntity<Object> response = exceptionHandler.handleResourceNotFoundException(exception);

        assertNotNull(response);
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());

        Map<String, Object> body = (Map<String, Object>) response.getBody();
        assertNotNull(body);
        assertEquals(404, body.get("status"));
        assertEquals("Recurso não encontrado", body.get("error"));
        assertEquals("Recurso não encontrado", body.get("message"));
        assertNotNull(body.get("timestamp"));
    }

    @Test
    @DisplayName("Deve tratar ResourceAlreadyRegisteredException corretamente")
    void handleResourceAlreadyRegisteredException_ReturnsConflict() {
        ResourceAlreadyRegisteredException exception =
                new ResourceAlreadyRegisteredException("Email já cadastrado");

        ResponseEntity<Object> response =
                exceptionHandler.handleResourceAlreadyRegisteredException(exception);

        assertNotNull(response);
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());

        Map<String, Object> body = (Map<String, Object>) response.getBody();
        assertNotNull(body);
        assertEquals(409, body.get("status"));
        assertEquals("Informação já cadastrada", body.get("error"));
        assertEquals("Email já cadastrado", body.get("message"));
        assertNotNull(body.get("timestamp"));
    }

    @Test
    @DisplayName("Deve tratar UnauthorizedException corretamente")
    void handleUnauthorizedException_ReturnsUnauthorized() {
        UnauthorizedException exception = new UnauthorizedException("Credenciais inválidas");

        ResponseEntity<Object> response = exceptionHandler.handleUnauthorizedException(exception);

        assertNotNull(response);
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());

        Map<String, Object> body = (Map<String, Object>) response.getBody();
        assertNotNull(body);
        assertEquals(401, body.get("status"));
        assertEquals("Não autorizado", body.get("error"));
        assertEquals("Credenciais inválidas", body.get("message"));
        assertNotNull(body.get("timestamp"));
    }

    @Test
    @DisplayName("Deve tratar ForbiddenException corretamente")
    void handleForbiddenException_ReturnsForbidden() {
        ForbiddenException exception = new ForbiddenException("Acesso negado");

        ResponseEntity<Object> response = exceptionHandler.handleForbiddenException(exception);

        assertNotNull(response);
        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());

        Map<String, Object> body = (Map<String, Object>) response.getBody();
        assertNotNull(body);
        assertEquals(403, body.get("status"));
        assertEquals("Acesso proibido", body.get("error"));
        assertEquals("Acesso negado", body.get("message"));
        assertNotNull(body.get("timestamp"));
    }

    @Test
    @DisplayName("Deve tratar MethodArgumentNotValidException corretamente")
    void handleValidationException_ReturnsBadRequest() {
        MethodArgumentNotValidException exception = mock(MethodArgumentNotValidException.class);
        BindingResult bindingResult = mock(BindingResult.class);
        FieldError fieldError = new FieldError("client", "email", "Email inválido");

        when(exception.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getAllErrors()).thenReturn(List.of(fieldError));

        ResponseEntity<Object> response = exceptionHandler.handleValidationException(exception);

        assertNotNull(response);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());

        Map<String, Object> body = (Map<String, Object>) response.getBody();
        assertNotNull(body);
        assertEquals(400, body.get("status"));
        assertEquals("Erro de validação", body.get("error"));
        assertEquals("Email inválido", body.get("message"));
        assertNotNull(body.get("timestamp"));
    }

    @Test
    @DisplayName("Deve tratar IllegalArgumentException corretamente")
    void handleIllegalArgumentException_ReturnsBadRequest() {
        IllegalArgumentException exception = new IllegalArgumentException("Argumento inválido");

        ResponseEntity<Object> response = exceptionHandler.handleIllegalArgumentException(exception);

        assertNotNull(response);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());

        Map<String, Object> body = (Map<String, Object>) response.getBody();
        assertNotNull(body);
        assertEquals(400, body.get("status"));
        assertEquals("Argumento ilegal", body.get("error"));
        assertEquals("Argumento inválido", body.get("message"));
        assertNotNull(body.get("timestamp"));
    }

    @Test
    @DisplayName("Deve tratar InvalidTransactionDateException com detalhes completos")
    void handleInvalidTransactionDateException_ReturnsBadRequestWithDetails() {
        InvalidTransactionDateException exception =
                new InvalidTransactionDateException("Data inválida", "EXPENSE", 15, true);

        ResponseEntity<Object> response = exceptionHandler.handleInvalidTransactionDate(exception);

        assertNotNull(response);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());

        Map<String, Object> body = (Map<String, Object>) response.getBody();
        assertNotNull(body);
        assertEquals(400, body.get("status"));
        assertEquals("Data de transação inválida", body.get("error"));
        assertEquals("Data inválida", body.get("message"));
        assertNotNull(body.get("timestamp"));

        Map<String, Object> details = (Map<String, Object>) body.get("details");
        assertNotNull(details);
        assertEquals("EXPENSE", details.get("transaction_type"));
        assertEquals(15, details.get("days_out_of_range"));
        assertEquals(true, details.get("is_late"));
        assertEquals(false, details.get("is_advanced"));
    }

    @Test
    @DisplayName("Deve tratar InvalidTransactionDateException com construtor simplificado")
    void handleInvalidTransactionDateException_WithSimpleConstructor() {
        InvalidTransactionDateException exception =
                new InvalidTransactionDateException("Data fora do período permitido");

        ResponseEntity<Object> response = exceptionHandler.handleInvalidTransactionDate(exception);

        assertNotNull(response);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());

        Map<String, Object> body = (Map<String, Object>) response.getBody();
        assertNotNull(body);
        assertEquals(400, body.get("status"));
        assertEquals("Data de transação inválida", body.get("error"));
        assertEquals("Data fora do período permitido", body.get("message"));

        Map<String, Object> details = (Map<String, Object>) body.get("details");
        assertNotNull(details);
        assertEquals("transação", details.get("transaction_type"));
        assertEquals(0, details.get("days_out_of_range"));
        assertEquals(false, details.get("is_late"));
        assertEquals(true, details.get("is_advanced")); // Quando não é late, é advanced
    }

    @Test
    @DisplayName("Deve calcular isAdvanced corretamente baseado em isLate")
    void handleInvalidTransactionDateException_CalculatesIsAdvancedCorrectly() {
        // Quando isLate = true, isAdvanced = false
        InvalidTransactionDateException exceptionLate =
                new InvalidTransactionDateException("Transação atrasada", "REVENUE", 30, true);

        ResponseEntity<Object> responseLate = exceptionHandler.handleInvalidTransactionDate(exceptionLate);
        Map<String, Object> bodyLate = (Map<String, Object>) responseLate.getBody();
        Map<String, Object> detailsLate = (Map<String, Object>) bodyLate.get("details");

        assertEquals(true, detailsLate.get("is_late"));
        assertEquals(false, detailsLate.get("is_advanced"));

        // Quando isLate = false, isAdvanced = true
        InvalidTransactionDateException exceptionAdvanced =
                new InvalidTransactionDateException("Transação adiantada", "EXPENSE", 45, false);

        ResponseEntity<Object> responseAdvanced = exceptionHandler.handleInvalidTransactionDate(exceptionAdvanced);
        Map<String, Object> bodyAdvanced = (Map<String, Object>) responseAdvanced.getBody();
        Map<String, Object> detailsAdvanced = (Map<String, Object>) bodyAdvanced.get("details");

        assertEquals(false, detailsAdvanced.get("is_late"));
        assertEquals(true, detailsAdvanced.get("is_advanced"));
    }

    @Test
    @DisplayName("Deve incluir daysOutOfRange nos detalhes")
    void handleInvalidTransactionDateException_IncludesDaysOutOfRange() {
        InvalidTransactionDateException exception =
                new InvalidTransactionDateException("Data muito antiga", "EXPENSE", 60, true);

        ResponseEntity<Object> response = exceptionHandler.handleInvalidTransactionDate(exception);

        Map<String, Object> body = (Map<String, Object>) response.getBody();
        Map<String, Object> details = (Map<String, Object>) body.get("details");

        assertEquals(60, details.get("days_out_of_range"));
    }

    @Test
    @DisplayName("Deve incluir transactionType nos detalhes")
    void handleInvalidTransactionDateException_IncludesTransactionType() {
        InvalidTransactionDateException expenseException =
                new InvalidTransactionDateException("Data inválida", "EXPENSE", 10, true);
        InvalidTransactionDateException revenueException =
                new InvalidTransactionDateException("Data inválida", "REVENUE", 10, true);

        ResponseEntity<Object> expenseResponse = exceptionHandler.handleInvalidTransactionDate(expenseException);
        ResponseEntity<Object> revenueResponse = exceptionHandler.handleInvalidTransactionDate(revenueException);

        Map<String, Object> expenseBody = (Map<String, Object>) expenseResponse.getBody();
        Map<String, Object> expenseDetails = (Map<String, Object>) expenseBody.get("details");

        Map<String, Object> revenueBody = (Map<String, Object>) revenueResponse.getBody();
        Map<String, Object> revenueDetails = (Map<String, Object>) revenueBody.get("details");

        assertEquals("EXPENSE", expenseDetails.get("transaction_type"));
        assertEquals("REVENUE", revenueDetails.get("transaction_type"));
    }

    @Test
    @DisplayName("Deve tratar RankerServiceUnavailableException corretamente")
    void handleRankerServiceUnavailableException_ReturnsServiceUnavailable() {
        RankerServiceUnavailableException exception =
                new RankerServiceUnavailableException("Serviço indisponível");

        ResponseEntity<Object> response = exceptionHandler.handleRankerServiceUnavailable(exception);

        assertNotNull(response);
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());

        Map<String, Object> body = (Map<String, Object>) response.getBody();
        assertNotNull(body);
        assertEquals(503, body.get("status"));
        assertEquals("Serviço de análise indisponível", body.get("error"));
        assertThat((String) body.get("message"))
                .contains("temporariamente indisponível");
        assertEquals("Serviço indisponível", body.get("details"));
        assertNotNull(body.get("timestamp"));
    }

    @Test
    @DisplayName("Deve tratar RankerServiceException corretamente")
    void handleRankerServiceException_ReturnsBadGateway() {
        RankerServiceException exception = new RankerServiceException("Erro no serviço externo");

        ResponseEntity<Object> response = exceptionHandler.handleRankerServiceException(exception);

        assertNotNull(response);
        assertEquals(HttpStatus.BAD_GATEWAY, response.getStatusCode());

        Map<String, Object> body = (Map<String, Object>) response.getBody();
        assertNotNull(body);
        assertEquals(502, body.get("status"));
        assertEquals("Erro no serviço de análise", body.get("error"));
        assertEquals("Erro no serviço externo", body.get("message"));
        assertNotNull(body.get("timestamp"));
    }

    @Test
    @DisplayName("Deve tratar HttpMediaTypeNotAcceptableException corretamente")
    void handleHttpMediaTypeNotAcceptableException_ReturnsNotAcceptable() {
        HttpMediaTypeNotAcceptableException exception =
                new HttpMediaTypeNotAcceptableException(List.of(MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = exceptionHandler.handleMediaTypeNotAcceptable(exception);

        assertNotNull(response);
        assertEquals(HttpStatus.NOT_ACCEPTABLE, response.getStatusCode());

        Map<String, Object> body = (Map<String, Object>) response.getBody();
        assertNotNull(body);
        assertEquals(406, body.get("status"));
        assertEquals("Tipo de mídia não aceitável", body.get("error"));
        assertNotNull(body.get("message"));
        assertNotNull(body.get("supportedMediaTypes"));
        assertNotNull(body.get("timestamp"));
    }

    @Test
    @DisplayName("Deve tratar Exception genérica corretamente")
    void handleGenericException_ReturnsInternalServerError() {
        Exception exception = new Exception("Erro inesperado");

        ResponseEntity<Object> response = exceptionHandler.handleGenericException(exception);

        assertNotNull(response);
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());

        Map<String, Object> body = (Map<String, Object>) response.getBody();
        assertNotNull(body);
        assertEquals(500, body.get("status"));
        assertEquals("Erro interno do servidor", body.get("error"));
        assertEquals("Erro inesperado", body.get("message"));
        assertNotNull(body.get("timestamp"));
    }

    @Test
    @DisplayName("Deve incluir timestamp em todas as respostas")
    void allHandlers_IncludeTimestamp() {
        ResponseEntity<Object> response1 = exceptionHandler
                .handleResourceNotFoundException(new ResourceNotFoundException("Teste"));
        ResponseEntity<Object> response2 = exceptionHandler
                .handleUnauthorizedException(new UnauthorizedException("Teste"));
        ResponseEntity<Object> response3 = exceptionHandler
                .handleGenericException(new Exception("Teste"));

        Map<String, Object> body1 = (Map<String, Object>) response1.getBody();
        Map<String, Object> body2 = (Map<String, Object>) response2.getBody();
        Map<String, Object> body3 = (Map<String, Object>) response3.getBody();

        assertNotNull(body1.get("timestamp"));
        assertNotNull(body2.get("timestamp"));
        assertNotNull(body3.get("timestamp"));

        assertThat(body1.get("timestamp")).isInstanceOf(LocalDateTime.class);
        assertThat(body2.get("timestamp")).isInstanceOf(LocalDateTime.class);
        assertThat(body3.get("timestamp")).isInstanceOf(LocalDateTime.class);
    }

    @Test
    @DisplayName("Deve retornar status HTTP correto para cada exceção")
    void allHandlers_ReturnCorrectHttpStatus() {
        assertThat(exceptionHandler
                .handleResourceNotFoundException(new ResourceNotFoundException(""))
                .getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

        assertThat(exceptionHandler
                .handleResourceAlreadyRegisteredException(new ResourceAlreadyRegisteredException(""))
                .getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        assertThat(exceptionHandler
                .handleUnauthorizedException(new UnauthorizedException(""))
                .getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        assertThat(exceptionHandler
                .handleForbiddenException(new ForbiddenException(""))
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        assertThat(exceptionHandler
                .handleIllegalArgumentException(new IllegalArgumentException(""))
                .getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        assertThat(exceptionHandler
                .handleGenericException(new Exception(""))
                .getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @Test
    @DisplayName("Deve preservar mensagem original da exceção")
    void allHandlers_PreserveOriginalExceptionMessage() {
        String originalMessage = "Mensagem de erro específica";

        ResponseEntity<Object> response = exceptionHandler
                .handleResourceNotFoundException(new ResourceNotFoundException(originalMessage));

        Map<String, Object> body = (Map<String, Object>) response.getBody();
        assertEquals(originalMessage, body.get("message"));
    }

    @Test
    @DisplayName("Deve tratar MethodArgumentNotValidException sem erros")
    void handleValidationException_WithNoErrors_ReturnsDefaultMessage() {
        MethodArgumentNotValidException exception = mock(MethodArgumentNotValidException.class);
        BindingResult bindingResult = mock(BindingResult.class);

        when(exception.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getAllErrors()).thenReturn(List.of());

        ResponseEntity<Object> response = exceptionHandler.handleValidationException(exception);

        Map<String, Object> body = (Map<String, Object>) response.getBody();
        assertEquals("Erro de validação", body.get("message"));
    }

    @Test
    @DisplayName("Deve incluir todos os campos obrigatórios na resposta")
    void allHandlers_IncludeRequiredFields() {
        ResponseEntity<Object> response = exceptionHandler
                .handleResourceNotFoundException(new ResourceNotFoundException("Teste"));

        Map<String, Object> body = (Map<String, Object>) response.getBody();

        assertThat(body).containsKeys("timestamp", "status", "error", "message");
    }

    @Test
    @DisplayName("Deve manter estrutura consistente em todas as respostas")
    void allHandlers_MaintainConsistentStructure() {
        ResponseEntity<Object> response1 = exceptionHandler
                .handleResourceNotFoundException(new ResourceNotFoundException("Teste"));
        ResponseEntity<Object> response2 = exceptionHandler
                .handleUnauthorizedException(new UnauthorizedException("Teste"));

        Map<String, Object> body1 = (Map<String, Object>) response1.getBody();
        Map<String, Object> body2 = (Map<String, Object>) response2.getBody();

        assertThat(body1.keySet()).containsAll(List.of("timestamp", "status", "error", "message"));
        assertThat(body2.keySet()).containsAll(List.of("timestamp", "status", "error", "message"));
    }
}
