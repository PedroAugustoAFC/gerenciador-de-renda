package com.nassau.gerenciador_de_renda.expense.service;

import com.nassau.gerenciador_de_renda.api.client.model.Client;
import com.nassau.gerenciador_de_renda.api.client.service.ClientService;
import com.nassau.gerenciador_de_renda.api.exceptions.ResourceAlreadyRegisteredException;
import com.nassau.gerenciador_de_renda.api.exceptions.ResourceNotFoundException;
import com.nassau.gerenciador_de_renda.api.expense.dto.ExpenseDTO;
import com.nassau.gerenciador_de_renda.api.expense.dto.ExpenseReportDTO;
import com.nassau.gerenciador_de_renda.api.expense.dto.ExpenseUpdateDTO;
import com.nassau.gerenciador_de_renda.api.expense.model.Expense;
import com.nassau.gerenciador_de_renda.api.expense.model.expenseEnum.ExpenseCategory;
import com.nassau.gerenciador_de_renda.api.expense.model.expenseEnum.ExpensePaymentMethod;
import com.nassau.gerenciador_de_renda.api.expense.repository.ExpenseRepository;
import com.nassau.gerenciador_de_renda.api.expense.service.ExpenseService;
import com.nassau.gerenciador_de_renda.api.financeInfo.service.FinanceInfoService;
import com.nassau.gerenciador_de_renda.api.validator.FinancialDateValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExpenseServiceTest {

    @Mock
    private ExpenseRepository expenseRepository;

    @Mock
    private ClientService clientService;

    @Mock
    private FinancialDateValidator financialDateValidator;

    @Mock
    private FinanceInfoService financeInfoService;

    @InjectMocks
    private ExpenseService expenseService;

    private UUID clientId;
    private UUID expenseId;
    private Expense expense;
    private Client client;

    @BeforeEach
    void setUp() {
        clientId = UUID.randomUUID();
        expenseId = UUID.randomUUID();

        client = new Client();
        client.setId(clientId);
        client.setName("João Silva");
        client.setEmail("joao@email.com");

        expense = new Expense();
        expense.setId(expenseId);
        expense.setDescription("Supermercado");
        expense.setAmount(new BigDecimal("150.00"));
        expense.setDateCreated(LocalDateTime.now());
        expense.setDatePaid(LocalDate.now());
        expense.setCategory(ExpenseCategory.ALIMENTACAO);
        expense.setPaymentMethod(ExpensePaymentMethod.DEBITO);
        expense.setPayer("João");
        expense.setClientId(clientId);
        expense.setClient(client);
    }

    @Test
    @DisplayName("Deve retornar lista de despesas por cliente")
    void shouldGetAllExpensesByClient() {
        List<Expense> expenses = Arrays.asList(expense);
        when(expenseRepository.findExpensesByClientId(clientId)).thenReturn(expenses);

        List<ExpenseDTO> result = expenseService.getAllExpensesByClient(clientId);

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(expense.getDescription(), result.get(0).getDescription());
        verify(expenseRepository, times(1)).findExpensesByClientId(clientId);
    }

    @Test
    @DisplayName("Deve retornar lista vazia quando cliente não tem despesas")
    void shouldReturnEmptyListWhenClientHasNoExpenses() {
        when(expenseRepository.findExpensesByClientId(clientId)).thenReturn(Collections.emptyList());

        List<ExpenseDTO> result = expenseService.getAllExpensesByClient(clientId);

        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(expenseRepository, times(1)).findExpensesByClientId(clientId);
    }

    @Test
    @DisplayName("Deve criar despesa com sucesso")
    void shouldCreateExpenseSuccessfully() {
        when(expenseRepository.save(any(Expense.class))).thenReturn(expense);
        doNothing().when(financialDateValidator).validateExpenseDate(any(LocalDate.class));

        ExpenseDTO result = expenseService.createExpense(expense);

        assertNotNull(result);
        assertEquals(expense.getDescription(), result.getDescription());
        assertEquals(expense.getAmount(), result.getAmount());
        verify(financialDateValidator, times(1)).validateExpenseDate(expense.getDatePaid());
        verify(expenseRepository, times(1)).save(expense);
    }

    @Test
    @DisplayName("Deve atualizar descrição da despesa")
    void shouldUpdateExpenseDescription() {
        ExpenseUpdateDTO updateDTO = new ExpenseUpdateDTO();
        updateDTO.setDescription("Nova descrição");

        when(expenseRepository.findById(expenseId)).thenReturn(Optional.of(expense));
        when(expenseRepository.save(any(Expense.class))).thenReturn(expense);

        ExpenseDTO result = expenseService.updateExpense(expenseId, updateDTO);

        assertNotNull(result);
        verify(expenseRepository, times(1)).findById(expenseId);
        verify(expenseRepository, times(1)).save(expense);
    }

    @Test
    @DisplayName("Deve atualizar valor da despesa")
    void shouldUpdateExpenseAmount() {
        ExpenseUpdateDTO updateDTO = new ExpenseUpdateDTO();
        updateDTO.setAmount(new BigDecimal("200.00"));

        when(expenseRepository.findById(expenseId)).thenReturn(Optional.of(expense));
        when(expenseRepository.save(any(Expense.class))).thenReturn(expense);

        ExpenseDTO result = expenseService.updateExpense(expenseId, updateDTO);

        assertNotNull(result);
        verify(expenseRepository, times(1)).save(expense);
    }

    @Test
    @DisplayName("Deve atualizar data de pagamento da despesa")
    void shouldUpdateExpenseDatePaid() {
        ExpenseUpdateDTO updateDTO = new ExpenseUpdateDTO();
        LocalDate newDate = LocalDate.now().plusDays(1);
        updateDTO.setDatePaid(newDate);

        when(expenseRepository.findById(expenseId)).thenReturn(Optional.of(expense));
        when(expenseRepository.save(any(Expense.class))).thenReturn(expense);
        doNothing().when(financialDateValidator).validateExpenseDate(newDate);

        ExpenseDTO result = expenseService.updateExpense(expenseId, updateDTO);

        assertNotNull(result);
        verify(financialDateValidator, times(1)).validateExpenseDate(newDate);
        verify(expenseRepository, times(1)).save(expense);
    }

    @Test
    @DisplayName("Deve lançar exceção ao atualizar com descrição igual")
    void shouldThrowExceptionWhenUpdatingWithSameDescription() {
        ExpenseUpdateDTO updateDTO = new ExpenseUpdateDTO();
        updateDTO.setDescription("Supermercado");

        when(expenseRepository.findById(expenseId)).thenReturn(Optional.of(expense));

        assertThrows(ResourceAlreadyRegisteredException.class,
                () -> expenseService.updateExpense(expenseId, updateDTO));
        verify(expenseRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve lançar exceção ao atualizar com valor igual")
    void shouldThrowExceptionWhenUpdatingWithSameAmount() {
        ExpenseUpdateDTO updateDTO = new ExpenseUpdateDTO();
        updateDTO.setAmount(new BigDecimal("150.00"));

        when(expenseRepository.findById(expenseId)).thenReturn(Optional.of(expense));

        assertThrows(ResourceAlreadyRegisteredException.class,
                () -> expenseService.updateExpense(expenseId, updateDTO));
        verify(expenseRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve lançar exceção ao atualizar com data igual")
    void shouldThrowExceptionWhenUpdatingWithSameDate() {
        ExpenseUpdateDTO updateDTO = new ExpenseUpdateDTO();
        updateDTO.setDatePaid(expense.getDatePaid());

        when(expenseRepository.findById(expenseId)).thenReturn(Optional.of(expense));

        assertThrows(ResourceAlreadyRegisteredException.class,
                () -> expenseService.updateExpense(expenseId, updateDTO));
        verify(expenseRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve lançar exceção ao atualizar despesa inexistente")
    void shouldThrowExceptionWhenUpdatingNonExistentExpense() {
        ExpenseUpdateDTO updateDTO = new ExpenseUpdateDTO();
        updateDTO.setDescription("Nova descrição");

        when(expenseRepository.findById(expenseId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> expenseService.updateExpense(expenseId, updateDTO));
        verify(expenseRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve deletar despesa futura e atualizar patrimônio")
    void shouldDeleteFutureExpenseAndUpdateNetWorth() {
        expense.setDatePaid(LocalDate.now().plusDays(5));
        when(expenseRepository.findById(expenseId)).thenReturn(Optional.of(expense));
        when(financeInfoService.updateNetWorthAfterExpense(any(), any())).thenReturn(any());

        expenseService.deleteExpense(expenseId);

        verify(expenseRepository, times(1)).findById(expenseId);
        verify(financeInfoService, times(1)).updateNetWorthAfterExpense(
                expense.getClientId(), expense.getAmount());
        verify(expenseRepository, times(1)).deleteById(expenseId);
    }

    @Test
    @DisplayName("Deve deletar despesa passada sem atualizar patrimônio")
    void shouldDeletePastExpenseWithoutUpdatingNetWorth() {
        expense.setDatePaid(LocalDate.now().minusDays(5));
        when(expenseRepository.findById(expenseId)).thenReturn(Optional.of(expense));
        doNothing().when(expenseRepository).deleteById(expenseId);

        expenseService.deleteExpense(expenseId);

        verify(expenseRepository, times(1)).findById(expenseId);
        verify(financeInfoService, never()).updateNetWorthAfterExpense(any(), any());
        verify(expenseRepository, times(1)).deleteById(expenseId);
    }

    @Test
    @DisplayName("Deve lançar exceção ao deletar despesa inexistente")
    void shouldThrowExceptionWhenDeletingNonExistentExpense() {
        when(expenseRepository.findById(expenseId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> expenseService.deleteExpense(expenseId));
        verify(expenseRepository, never()).deleteById(any());
    }

    @Test
    @DisplayName("Deve gerar relatório de despesas sem filtro de categoria")
    void shouldGenerateExpenseReportWithoutCategoryFilter() {
        LocalDate startDate = LocalDate.now().minusDays(30);
        LocalDate endDate = LocalDate.now();
        List<Expense> expenses = Arrays.asList(expense);

        when(expenseRepository.findExpensesForReportWithClient(
                clientId, startDate, endDate, null)).thenReturn(expenses);

        ExpenseReportDTO result = expenseService.generateExpenseReport(
                clientId, startDate, endDate, null);

        assertNotNull(result);
        assertEquals(1, result.getTotalExpenses());
        assertFalse(result.isFilteredByCategory());
        verify(expenseRepository, times(1)).findExpensesForReportWithClient(
                clientId, startDate, endDate, null);
    }

    @Test
    @DisplayName("Deve gerar relatório de despesas com filtro de categoria")
    void shouldGenerateExpenseReportWithCategoryFilter() {
        LocalDate startDate = LocalDate.now().minusDays(30);
        LocalDate endDate = LocalDate.now();
        List<Expense> expenses = Arrays.asList(expense);

        when(expenseRepository.findExpensesForReportWithClient(
                clientId, startDate, endDate, ExpenseCategory.ALIMENTACAO)).thenReturn(expenses);

        ExpenseReportDTO result = expenseService.generateExpenseReport(
                clientId, startDate, endDate, "Alimentação");

        assertNotNull(result);
        assertEquals(1, result.getTotalExpenses());
        assertTrue(result.isFilteredByCategory());
        verify(expenseRepository, times(1)).findExpensesForReportWithClient(
                clientId, startDate, endDate, ExpenseCategory.ALIMENTACAO);
    }

    @Test
    @DisplayName("Deve ignorar categoria NENHUM no relatório")
    void shouldIgnoreNoneCategory() {
        LocalDate startDate = LocalDate.now().minusDays(30);
        LocalDate endDate = LocalDate.now();
        List<Expense> expenses = Arrays.asList(expense);

        when(expenseRepository.findExpensesForReportWithClient(
                clientId, startDate, endDate, null)).thenReturn(expenses);

        ExpenseReportDTO result = expenseService.generateExpenseReport(
                clientId, startDate, endDate, "Nenhum");

        assertNotNull(result);
        assertFalse(result.isFilteredByCategory());
        verify(expenseRepository, times(1)).findExpensesForReportWithClient(
                clientId, startDate, endDate, null);
    }

    @Test
    @DisplayName("Deve lançar exceção quando data inicial é posterior à final")
    void shouldThrowExceptionWhenStartDateAfterEndDate() {
        LocalDate startDate = LocalDate.now();
        LocalDate endDate = LocalDate.now().minusDays(10);

        assertThrows(IllegalArgumentException.class,
                () -> expenseService.generateExpenseReport(clientId, startDate, endDate, null));
        verify(expenseRepository, never()).findExpensesForReportWithClient(any(), any(), any(), any());
    }

    @Test
    @DisplayName("Deve lançar exceção quando categoria é inválida")
    void shouldThrowExceptionWhenCategoryIsInvalid() {
        LocalDate startDate = LocalDate.now().minusDays(30);
        LocalDate endDate = LocalDate.now();

        assertThrows(IllegalArgumentException.class,
                () -> expenseService.generateExpenseReport(clientId, startDate, endDate, "Categoria Inválida"));
        verify(expenseRepository, never()).findExpensesForReportWithClient(any(), any(), any(), any());
    }

    @Test
    @DisplayName("Deve lançar exceção quando não há despesas no período")
    void shouldThrowExceptionWhenNoExpensesFound() {
        LocalDate startDate = LocalDate.now().minusDays(30);
        LocalDate endDate = LocalDate.now();

        when(expenseRepository.findExpensesForReportWithClient(
                clientId, startDate, endDate, null)).thenReturn(Collections.emptyList());

        assertThrows(IllegalArgumentException.class,
                () -> expenseService.generateExpenseReport(clientId, startDate, endDate, null));
    }
}
