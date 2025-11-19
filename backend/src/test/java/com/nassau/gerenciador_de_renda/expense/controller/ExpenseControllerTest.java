package com.nassau.gerenciador_de_renda.expense.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.nassau.gerenciador_de_renda.api.configuration.GlobalExceptionHandler;
import com.nassau.gerenciador_de_renda.api.exceptions.ResourceNotFoundException;
import com.nassau.gerenciador_de_renda.api.expense.dto.ExpenseDTO;
import com.nassau.gerenciador_de_renda.api.expense.dto.ExpenseUpdateDTO;
import com.nassau.gerenciador_de_renda.api.expense.model.expenseEnum.ExpenseCategory;
import com.nassau.gerenciador_de_renda.api.expense.model.expenseEnum.ExpensePaymentMethod;
import com.nassau.gerenciador_de_renda.api.expense.service.ExpenseService;
import com.nassau.gerenciador_de_renda.api.expense.controller.ExpenseController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ExpenseController.class)
@WithMockUser
@Import(GlobalExceptionHandler.class)  // Importa o handler de exceções
class ExpenseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ExpenseService expenseService;

    private ObjectMapper objectMapper;
    private UUID expenseId;
    private ExpenseDTO expenseDTO;
    private ExpenseUpdateDTO expenseUpdateDTO;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());

        expenseId = UUID.randomUUID();

        expenseDTO = new ExpenseDTO();
        expenseDTO.setId(expenseId);
        expenseDTO.setDescription("Supermercado");
        expenseDTO.setAmount(new BigDecimal("150.00"));
        expenseDTO.setDateCreated(LocalDateTime.now());
        expenseDTO.setDatePaid(LocalDate.now());
        expenseDTO.setCategory(ExpenseCategory.ALIMENTACAO);
        expenseDTO.setPaymentMethod(ExpensePaymentMethod.DEBITO);
        expenseDTO.setPayer("João");

        expenseUpdateDTO = new ExpenseUpdateDTO();
    }

    @Test
    @DisplayName("PATCH /expenses/{id} - Deve atualizar despesa com sucesso")
    void shouldUpdateExpenseSuccessfully() throws Exception {
        expenseUpdateDTO.setDescription("Nova descrição");
        expenseUpdateDTO.setAmount(new BigDecimal("200.00"));

        when(expenseService.updateExpense(eq(expenseId), any(ExpenseUpdateDTO.class)))
                .thenReturn(expenseDTO);

        String updateJson = objectMapper.writeValueAsString(expenseUpdateDTO);

        mockMvc.perform(patch("/expenses/{id}", expenseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(expenseId.toString()))
                .andExpect(jsonPath("$.description").exists());

        verify(expenseService, times(1)).updateExpense(eq(expenseId), any(ExpenseUpdateDTO.class));
    }

    @Test
    @DisplayName("PATCH /expenses/{id} - Deve atualizar apenas descrição")
    void shouldUpdateOnlyDescription() throws Exception {
        expenseUpdateDTO.setDescription("Nova descrição");

        when(expenseService.updateExpense(eq(expenseId), any(ExpenseUpdateDTO.class)))
                .thenReturn(expenseDTO);

        String updateJson = objectMapper.writeValueAsString(expenseUpdateDTO);

        mockMvc.perform(patch("/expenses/{id}", expenseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));

        verify(expenseService, times(1)).updateExpense(eq(expenseId), any(ExpenseUpdateDTO.class));
    }

    @Test
    @DisplayName("PATCH /expenses/{id} - Deve atualizar apenas valor")
    void shouldUpdateOnlyAmount() throws Exception {
        expenseUpdateDTO.setAmount(new BigDecimal("200.00"));

        when(expenseService.updateExpense(eq(expenseId), any(ExpenseUpdateDTO.class)))
                .thenReturn(expenseDTO);

        String updateJson = objectMapper.writeValueAsString(expenseUpdateDTO);

        mockMvc.perform(patch("/expenses/{id}", expenseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson)
                        .with(csrf()))
                .andExpect(status().isOk());

        verify(expenseService, times(1)).updateExpense(eq(expenseId), any(ExpenseUpdateDTO.class));
    }

    @Test
    @DisplayName("PATCH /expenses/{id} - Deve atualizar apenas data")
    void shouldUpdateOnlyDate() throws Exception {
        expenseUpdateDTO.setDatePaid(LocalDate.now().plusDays(1));

        when(expenseService.updateExpense(eq(expenseId), any(ExpenseUpdateDTO.class)))
                .thenReturn(expenseDTO);

        String updateJson = objectMapper.writeValueAsString(expenseUpdateDTO);

        mockMvc.perform(patch("/expenses/{id}", expenseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson)
                        .with(csrf()))
                .andExpect(status().isOk());

        verify(expenseService, times(1)).updateExpense(eq(expenseId), any(ExpenseUpdateDTO.class));
    }

    @Test
    @DisplayName("PATCH /expenses/{id} - Deve retornar 404 para despesa inexistente")
    void shouldReturn404ForNonExistentExpense() throws Exception {
        expenseUpdateDTO.setDescription("Nova descrição");

        when(expenseService.updateExpense(eq(expenseId), any(ExpenseUpdateDTO.class)))
                .thenThrow(new ResourceNotFoundException("Despesa não encontrada"));

        String updateJson = objectMapper.writeValueAsString(expenseUpdateDTO);

        mockMvc.perform(patch("/expenses/{id}", expenseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson)
                        .with(csrf()))
                .andExpect(status().isNotFound());

        verify(expenseService, times(1)).updateExpense(eq(expenseId), any(ExpenseUpdateDTO.class));
    }

    @Test
    @DisplayName("PATCH /expenses/{id} - Deve validar valor mínimo")
    void shouldValidateMinimumAmount() throws Exception {
        expenseUpdateDTO.setAmount(new BigDecimal("0.00"));

        String updateJson = objectMapper.writeValueAsString(expenseUpdateDTO);

        mockMvc.perform(patch("/expenses/{id}", expenseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson)
                        .with(csrf()))
                .andExpect(status().isBadRequest());

        verify(expenseService, never()).updateExpense(any(), any());
    }

    @Test
    @DisplayName("PATCH /expenses/{id} - Deve validar tamanho máximo da descrição")
    void shouldValidateDescriptionMaxLength() throws Exception {
        String longDescription = "a".repeat(300);
        expenseUpdateDTO.setDescription(longDescription);

        String updateJson = objectMapper.writeValueAsString(expenseUpdateDTO);

        mockMvc.perform(patch("/expenses/{id}", expenseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson)
                        .with(csrf()))
                .andExpect(status().isBadRequest());

        verify(expenseService, never()).updateExpense(any(), any());
    }

    @Test
    @DisplayName("PATCH /expenses/{id} - Deve validar precisão do valor")
    void shouldValidateAmountPrecision() throws Exception {
        expenseUpdateDTO.setAmount(new BigDecimal("123456789012345.123")); // Mais de 2 casas decimais

        String updateJson = objectMapper.writeValueAsString(expenseUpdateDTO);

        mockMvc.perform(patch("/expenses/{id}", expenseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson)
                        .with(csrf()))
                .andExpect(status().isBadRequest());

        verify(expenseService, never()).updateExpense(any(), any());
    }

    @Test
    @DisplayName("DELETE /expenses/{id} - Deve deletar despesa com sucesso")
    void shouldDeleteExpenseSuccessfully() throws Exception {
        mockMvc.perform(delete("/expenses/{id}", expenseId)
                        .with(csrf()))
                .andExpect(status().isNoContent());

        verify(expenseService, times(1)).deleteExpense(expenseId);
    }

    @Test
    @DisplayName("DELETE /expenses/{id} - Deve retornar 404 para despesa inexistente")
    void shouldReturn404WhenDeletingNonExistentExpense() throws Exception {
        doThrow(new ResourceNotFoundException("Despesa não encontrada"))
                .when(expenseService).deleteExpense(expenseId);

        mockMvc.perform(delete("/expenses/{id}", expenseId)
                        .with(csrf()))
                .andExpect(status().isNotFound());

        verify(expenseService, times(1)).deleteExpense(expenseId);
    }

    @Test
    @DisplayName("PATCH /expenses/{id} - Deve aceitar body vazio")
    void shouldAcceptEmptyBody() throws Exception {
        when(expenseService.updateExpense(eq(expenseId), any(ExpenseUpdateDTO.class)))
                .thenReturn(expenseDTO);

        mockMvc.perform(patch("/expenses/{id}", expenseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .with(csrf()))
                .andExpect(status().isOk());

        verify(expenseService, times(1)).updateExpense(eq(expenseId), any(ExpenseUpdateDTO.class));
    }

    @Test
    @DisplayName("DELETE /expenses/{id} - Deve rejeitar formato UUID inválido")
    void shouldValidateUUIDFormat() throws Exception {
        mockMvc.perform(delete("/expenses/{id}", "invalid-uuid")
                        .with(csrf()))
                .andExpect(status().is4xxClientError());

        verify(expenseService, never()).deleteExpense(any());
    }

    @Test
    @DisplayName("PATCH /expenses/{id} - Deve atualizar com valores válidos no limite")
    void shouldUpdateWithValidBoundaryValues() throws Exception {
        expenseUpdateDTO.setDescription("a".repeat(255)); // Tamanho máximo
        expenseUpdateDTO.setAmount(new BigDecimal("999999999999999.99")); // Valor máximo válido

        when(expenseService.updateExpense(eq(expenseId), any(ExpenseUpdateDTO.class)))
                .thenReturn(expenseDTO);

        String updateJson = objectMapper.writeValueAsString(expenseUpdateDTO);

        mockMvc.perform(patch("/expenses/{id}", expenseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson)
                        .with(csrf()))
                .andExpect(status().isOk());

        verify(expenseService, times(1)).updateExpense(eq(expenseId), any(ExpenseUpdateDTO.class));
    }
}
