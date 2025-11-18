package com.nassau.gerenciador_de_renda.expense.repository;

import com.nassau.gerenciador_de_renda.api.client.model.Client;
import com.nassau.gerenciador_de_renda.api.client.repository.ClientRepository;
import com.nassau.gerenciador_de_renda.api.expense.model.Expense;
import com.nassau.gerenciador_de_renda.api.expense.model.expenseEnum.ExpenseCategory;
import com.nassau.gerenciador_de_renda.api.expense.model.expenseEnum.ExpensePaymentMethod;
import com.nassau.gerenciador_de_renda.api.expense.repository.ExpenseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
class ExpenseRepositoryTest {

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private ClientRepository clientRepository;

    private Client client;
    private Expense expense1;
    private Expense expense2;
    private Expense expense3;

    @BeforeEach
    void setUp() {
        // Criar e salvar cliente
        client = new Client();
        client.setName("João Silva");
        client.setEmail("joao@email.com");
        client.setPassword("senha123");
        client = clientRepository.save(client);

        // Criar despesas
        expense1 = createExpense(
                "Supermercado",
                new BigDecimal("150.00"),
                LocalDate.now().minusDays(5),
                ExpenseCategory.ALIMENTACAO,
                ExpensePaymentMethod.DEBITO,
                "João"
        );

        expense2 = createExpense(
                "Farmácia",
                new BigDecimal("80.00"),
                LocalDate.now().minusDays(3),
                ExpenseCategory.SAUDE,
                ExpensePaymentMethod.PIX,
                "Maria"
        );

        expense3 = createExpense(
                "Restaurante",
                new BigDecimal("120.00"),
                LocalDate.now().minusDays(1),
                ExpenseCategory.ALIMENTACAO,
                ExpensePaymentMethod.CREDITO_VISTA,
                "João"
        );

        expense1 = expenseRepository.save(expense1);
        expense2 = expenseRepository.save(expense2);
        expense3 = expenseRepository.save(expense3);
    }

    private Expense createExpense(String description, BigDecimal amount, LocalDate datePaid,
                                  ExpenseCategory category, ExpensePaymentMethod paymentMethod,
                                  String payer) {
        Expense expense = new Expense();
        expense.setDescription(description);
        expense.setAmount(amount);
        expense.setDateCreated(LocalDateTime.now());
        expense.setDatePaid(datePaid);
        expense.setCategory(category);
        expense.setPaymentMethod(paymentMethod);
        expense.setPayer(payer);
        expense.setClientId(client.getId());
        return expense;
    }

    @Test
    @DisplayName("Deve encontrar despesas por ID do cliente")
    void shouldFindExpensesByClientId() {
        List<Expense> expenses = expenseRepository.findExpensesByClientId(client.getId());

        assertNotNull(expenses);
        assertEquals(3, expenses.size());
        assertTrue(expenses.stream().allMatch(e -> e.getClientId().equals(client.getId())));
    }

    @Test
    @DisplayName("Deve retornar despesas ordenadas por data de pagamento DESC")
    void shouldReturnExpensesOrderedByDatePaidDesc() {
        List<Expense> expenses = expenseRepository.findExpensesByClientId(client.getId());

        assertNotNull(expenses);
        assertEquals(3, expenses.size());
        // Verifica se está em ordem decrescente
        assertTrue(expenses.get(0).getDatePaid().isAfter(expenses.get(1).getDatePaid()));
        assertTrue(expenses.get(1).getDatePaid().isAfter(expenses.get(2).getDatePaid()));
    }

    @Test
    @DisplayName("Deve retornar lista vazia para cliente sem despesas")
    void shouldReturnEmptyListForClientWithoutExpenses() {
        UUID nonExistentClientId = UUID.randomUUID();
        List<Expense> expenses = expenseRepository.findExpensesByClientId(nonExistentClientId);

        assertNotNull(expenses);
        assertTrue(expenses.isEmpty());
    }

    @Test
    @DisplayName("Deve encontrar despesas para relatório com intervalo de datas")
    void shouldFindExpensesForReportWithDateRange() {
        LocalDate startDate = LocalDate.now().minusDays(10);
        LocalDate endDate = LocalDate.now();

        List<Expense> expenses = expenseRepository.findExpensesForReportWithClient(
                client.getId(), startDate, endDate, null);

        assertNotNull(expenses);
        assertEquals(3, expenses.size());
        assertTrue(expenses.stream().allMatch(e ->
                !e.getDatePaid().isBefore(startDate) && !e.getDatePaid().isAfter(endDate)));
    }

    @Test
    @DisplayName("Deve encontrar despesas para relatório com filtro de categoria")
    void shouldFindExpensesForReportWithCategoryFilter() {
        LocalDate startDate = LocalDate.now().minusDays(10);
        LocalDate endDate = LocalDate.now();

        List<Expense> expenses = expenseRepository.findExpensesForReportWithClient(
                client.getId(), startDate, endDate, ExpenseCategory.ALIMENTACAO);

        assertNotNull(expenses);
        assertEquals(2, expenses.size());
        assertTrue(expenses.stream().allMatch(e ->
                e.getCategory() == ExpenseCategory.ALIMENTACAO));
    }

    @Test
    @DisplayName("Deve encontrar despesas para relatório com categoria SAUDE")
    void shouldFindExpensesForReportWithHealthCategory() {
        LocalDate startDate = LocalDate.now().minusDays(10);
        LocalDate endDate = LocalDate.now();

        List<Expense> expenses = expenseRepository.findExpensesForReportWithClient(
                client.getId(), startDate, endDate, ExpenseCategory.SAUDE);

        assertNotNull(expenses);
        assertEquals(1, expenses.size());
        assertEquals(ExpenseCategory.SAUDE, expenses.get(0).getCategory());
        assertEquals("Farmácia", expenses.get(0).getDescription());
    }

    @Test
    @DisplayName("Deve retornar lista vazia quando não há despesas no período")
    void shouldReturnEmptyListWhenNoExpensesInPeriod() {
        LocalDate startDate = LocalDate.now().plusDays(1);
        LocalDate endDate = LocalDate.now().plusDays(10);

        List<Expense> expenses = expenseRepository.findExpensesForReportWithClient(
                client.getId(), startDate, endDate, null);

        assertNotNull(expenses);
        assertTrue(expenses.isEmpty());
    }

    @Test
    @DisplayName("Deve retornar lista vazia quando não há despesas da categoria no período")
    void shouldReturnEmptyListWhenNoCategoryExpensesInPeriod() {
        LocalDate startDate = LocalDate.now().minusDays(10);
        LocalDate endDate = LocalDate.now();

        List<Expense> expenses = expenseRepository.findExpensesForReportWithClient(
                client.getId(), startDate, endDate, ExpenseCategory.TRANSPORTE);

        assertNotNull(expenses);
        assertTrue(expenses.isEmpty());
    }

    @Test
    @DisplayName("Deve carregar cliente junto com despesas no relatório (JOIN FETCH)")
    void shouldFetchClientWithExpensesInReport() {
        LocalDate startDate = LocalDate.now().minusDays(10);
        LocalDate endDate = LocalDate.now();

        List<Expense> expenses = expenseRepository.findExpensesForReportWithClient(
                client.getId(), startDate, endDate, null);

        assertNotNull(expenses);
        assertFalse(expenses.isEmpty());
        // Verifica se o cliente foi carregado (não lazy)
        assertNotNull(expenses.get(0).getClient());
        assertEquals(client.getName(), expenses.get(0).getClient().getName());
    }

    @Test
    @DisplayName("Deve salvar despesa com sucesso")
    void shouldSaveExpenseSuccessfully() {
        Expense newExpense = createExpense(
                "Conta de luz",
                new BigDecimal("200.00"),
                LocalDate.now(),
                ExpenseCategory.SERVICOS_BASICOS,
                ExpensePaymentMethod.DEBITO_AUTOMATICO,
                "Pedro"
        );

        Expense savedExpense = expenseRepository.save(newExpense);

        assertNotNull(savedExpense);
        assertNotNull(savedExpense.getId());
        assertEquals("Conta de luz", savedExpense.getDescription());
        assertEquals(new BigDecimal("200.00"), savedExpense.getAmount());
    }

    @Test
    @DisplayName("Deve atualizar despesa existente")
    void shouldUpdateExistingExpense() {
        expense1.setDescription("Supermercado Atualizado");
        expense1.setAmount(new BigDecimal("175.00"));

        Expense updatedExpense = expenseRepository.save(expense1);

        assertNotNull(updatedExpense);
        assertEquals("Supermercado Atualizado", updatedExpense.getDescription());
        assertEquals(new BigDecimal("175.00"), updatedExpense.getAmount());
    }

    @Test
    @DisplayName("Deve deletar despesa por ID")
    void shouldDeleteExpenseById() {
        UUID expenseId = expense1.getId();

        expenseRepository.deleteById(expenseId);

        assertFalse(expenseRepository.findById(expenseId).isPresent());
    }

    @Test
    @DisplayName("Deve encontrar despesa por ID")
    void shouldFindExpenseById() {
        var foundExpense = expenseRepository.findById(expense1.getId());

        assertTrue(foundExpense.isPresent());
        assertEquals(expense1.getDescription(), foundExpense.get().getDescription());
        assertEquals(expense1.getAmount(), foundExpense.get().getAmount());
    }

    @Test
    @DisplayName("Deve retornar Optional vazio para ID inexistente")
    void shouldReturnEmptyOptionalForNonExistentId() {
        UUID nonExistentId = UUID.randomUUID();

        var foundExpense = expenseRepository.findById(nonExistentId);

        assertFalse(foundExpense.isPresent());
    }

    @Test
    @DisplayName("Deve contar total de despesas")
    void shouldCountTotalExpenses() {
        long count = expenseRepository.count();

        assertEquals(3, count);
    }

    @Test
    @DisplayName("Deve verificar se despesa existe por ID")
    void shouldCheckIfExpenseExistsById() {
        assertTrue(expenseRepository.existsById(expense1.getId()));
        assertFalse(expenseRepository.existsById(UUID.randomUUID()));
    }

    @Test
    @DisplayName("Deve encontrar todas as despesas")
    void shouldFindAllExpenses() {
        List<Expense> allExpenses = expenseRepository.findAll();

        assertNotNull(allExpenses);
        assertEquals(3, allExpenses.size());
    }

    @Test
    @DisplayName("Deve encontrar despesas em data específica")
    void shouldFindExpensesOnSpecificDate() {
        LocalDate specificDate = LocalDate.now().minusDays(1);
        LocalDate startDate = specificDate;
        LocalDate endDate = specificDate;

        List<Expense> expenses = expenseRepository.findExpensesForReportWithClient(
                client.getId(), startDate, endDate, null);

        assertNotNull(expenses);
        assertEquals(1, expenses.size());
        assertEquals(specificDate, expenses.get(0).getDatePaid());
    }

    @Test
    @DisplayName("Deve respeitar limites de data no relatório")
    void shouldRespectDateBoundariesInReport() {
        LocalDate startDate = LocalDate.now().minusDays(4);
        LocalDate endDate = LocalDate.now().minusDays(2);

        List<Expense> expenses = expenseRepository.findExpensesForReportWithClient(
                client.getId(), startDate, endDate, null);

        assertNotNull(expenses);
        assertEquals(1, expenses.size());
        assertEquals("Farmácia", expenses.get(0).getDescription());
    }
}
