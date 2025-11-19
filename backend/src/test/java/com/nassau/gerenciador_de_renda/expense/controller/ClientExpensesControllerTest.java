package com.nassau.gerenciador_de_renda.expense.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.nassau.gerenciador_de_renda.api.configuration.GlobalExceptionHandler;
import com.nassau.gerenciador_de_renda.api.expense.controller.ClientExpensesController;
import com.nassau.gerenciador_de_renda.api.expense.dto.ExpenseDTO;
import com.nassau.gerenciador_de_renda.api.expense.dto.ExpenseReportDTO;
import com.nassau.gerenciador_de_renda.api.expense.model.Expense;
import com.nassau.gerenciador_de_renda.api.expense.model.expenseEnum.ExpenseCategory;
import com.nassau.gerenciador_de_renda.api.expense.model.expenseEnum.ExpensePaymentMethod;
import com.nassau.gerenciador_de_renda.api.expense.service.ExpenseService;
import com.nassau.gerenciador_de_renda.api.financeInfo.service.FinanceInfoService;
import com.nassau.gerenciador_de_renda.api.security.ValidateAccessService;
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
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ClientExpensesController.class)
@WithMockUser
@Import(GlobalExceptionHandler.class)  // Importa o handler de exceções
class ClientExpensesControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ExpenseService expenseService;

    @MockBean
    private FinanceInfoService financeInfoService;

    @MockBean
    private ValidateAccessService validateAccessService;

    private ObjectMapper objectMapper;
    private UUID clientId;
    private ExpenseDTO expenseDTO;
    private Expense expense;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());

        clientId = UUID.randomUUID();

        expenseDTO = new ExpenseDTO();
        expenseDTO.setId(UUID.randomUUID());
        expenseDTO.setDescription("Supermercado");
        expenseDTO.setAmount(new BigDecimal("150.00"));
        expenseDTO.setDateCreated(LocalDateTime.now());
        expenseDTO.setDatePaid(LocalDate.now());
        expenseDTO.setCategory(ExpenseCategory.ALIMENTACAO);
        expenseDTO.setPaymentMethod(ExpensePaymentMethod.DEBITO);
        expenseDTO.setPayer("João");

        expense = new Expense();
        expense.setDescription("Supermercado");
        expense.setAmount(new BigDecimal("150.00"));
        expense.setDatePaid(LocalDate.now());
        expense.setCategory(ExpenseCategory.ALIMENTACAO);
        expense.setPaymentMethod(ExpensePaymentMethod.DEBITO);
        expense.setPayer("João");
    }

    @Test
    @DisplayName("GET /client/{id}/expenses - Deve listar todas as despesas do cliente")
    void shouldListAllClientExpenses() throws Exception {
        List<ExpenseDTO> expenses = Arrays.asList(expenseDTO);

        when(expenseService.getAllExpensesByClient(clientId)).thenReturn(expenses);

        mockMvc.perform(get("/client/{id}/expenses", clientId))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].description").value("Supermercado"))
                .andExpect(jsonPath("$[0].amount").value(150.00));

        verify(validateAccessService, times(1)).validateClientAccess(eq(clientId), any());
        verify(expenseService, times(1)).getAllExpensesByClient(clientId);
    }

    @Test
    @DisplayName("GET /client/{id}/expenses - Deve retornar lista vazia")
    void shouldReturnEmptyList() throws Exception {
        when(expenseService.getAllExpensesByClient(clientId)).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/client/{id}/expenses", clientId))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());

        verify(expenseService, times(1)).getAllExpensesByClient(clientId);
    }

    @Test
    @DisplayName("POST /client/{id}/expenses - Deve criar despesa com sucesso")
    void shouldCreateExpenseSuccessfully() throws Exception {
        when(expenseService.createExpense(any(Expense.class))).thenReturn(expenseDTO);

        String expenseJson = objectMapper.writeValueAsString(expense);

        mockMvc.perform(post("/client/{id}/expenses", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(expenseJson)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.description").value("Supermercado"))
                .andExpect(jsonPath("$.amount").value(150.00));

        verify(validateAccessService, times(1)).validateClientAccess(eq(clientId), any());
        verify(financeInfoService, times(1)).updateNetWorthAfterExpense(eq(clientId), any());
        verify(expenseService, times(1)).createExpense(any(Expense.class));
    }

    @Test
    @DisplayName("GET /client/{id}/expenses/report - Deve gerar relatório sem categoria")
    void shouldGenerateReportWithoutCategory() throws Exception {
        LocalDate startDate = LocalDate.of(2024, 1, 1);
        LocalDate endDate = LocalDate.of(2024, 1, 31);

        ExpenseReportDTO reportDTO = mock(ExpenseReportDTO.class);

        when(expenseService.generateExpenseReport(clientId, startDate, endDate, null))
                .thenReturn(reportDTO);

        mockMvc.perform(get("/client/{id}/expenses/report", clientId)
                        .param("startDate", "01/01/2024")
                        .param("endDate", "31/01/2024"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));

        verify(validateAccessService, times(1)).validateClientAccess(eq(clientId), any());
        verify(expenseService, times(1)).generateExpenseReport(clientId, startDate, endDate, null);
    }

    @Test
    @DisplayName("GET /client/{id}/expenses/report - Deve gerar relatório com categoria")
    void shouldGenerateReportWithCategory() throws Exception {
        LocalDate startDate = LocalDate.of(2024, 1, 1);
        LocalDate endDate = LocalDate.of(2024, 1, 31);
        String category = "Alimentação";

        ExpenseReportDTO reportDTO = mock(ExpenseReportDTO.class);

        when(expenseService.generateExpenseReport(clientId, startDate, endDate, category))
                .thenReturn(reportDTO);

        mockMvc.perform(get("/client/{id}/expenses/report", clientId)
                        .param("startDate", "01/01/2024")
                        .param("endDate", "31/01/2024")
                        .param("category", category))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));

        verify(expenseService, times(1)).generateExpenseReport(clientId, startDate, endDate, category);
    }

    @Test
    @DisplayName("POST /client/{id}/expenses - Deve validar valor mínimo")
    void shouldValidateMinimumAmount() throws Exception {
        expense.setAmount(new BigDecimal("0.00"));

        String expenseJson = objectMapper.writeValueAsString(expense);

        mockMvc.perform(post("/client/{id}/expenses", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(expenseJson)
                        .with(csrf()))
                .andExpect(status().isBadRequest());

        verify(expenseService, never()).createExpense(any());
    }

    @Test
    @DisplayName("POST /client/{id}/expenses - Deve validar formato de nome do pagador")
    void shouldValidatePayerNameFormat() throws Exception {
        expense.setPayer("123"); // Nome inválido (números)

        String expenseJson = objectMapper.writeValueAsString(expense);

        mockMvc.perform(post("/client/{id}/expenses", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(expenseJson)
                        .with(csrf()))
                .andExpect(status().isBadRequest());

        verify(expenseService, never()).createExpense(any());
    }
}
