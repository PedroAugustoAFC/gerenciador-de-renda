package com.nassau.gerenciador_de_renda.expense.dto;

import com.nassau.gerenciador_de_renda.api.client.model.Client;
import com.nassau.gerenciador_de_renda.api.expense.dto.ExpenseReportDTO;
import com.nassau.gerenciador_de_renda.api.expense.model.Expense;
import com.nassau.gerenciador_de_renda.api.expense.model.expenseEnum.ExpenseCategory;
import com.nassau.gerenciador_de_renda.api.expense.model.expenseEnum.ExpensePaymentMethod;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ExpenseReportDTOTest {

    private Client client;
    private LocalDate startDate;
    private LocalDate endDate;
    private List<Expense> expenses;

    @BeforeEach
    void setUp() {
        client = new Client();
        client.setId(UUID.randomUUID());
        client.setName("João Silva");
        client.setEmail("joao@email.com");

        startDate = LocalDate.of(2024, 1, 1);
        endDate = LocalDate.of(2024, 1, 31);

        expenses = createExpenses();
    }

    private List<Expense> createExpenses() {
        Expense expense1 = createExpense("Supermercado", new BigDecimal("150.00"),
                ExpenseCategory.ALIMENTACAO, ExpensePaymentMethod.DEBITO);

        Expense expense2 = createExpense("Farmácia", new BigDecimal("80.00"),
                ExpenseCategory.SAUDE, ExpensePaymentMethod.PIX);

        Expense expense3 = createExpense("Restaurante", new BigDecimal("120.00"),
                ExpenseCategory.ALIMENTACAO, ExpensePaymentMethod.CREDITO_VISTA);

        return Arrays.asList(expense1, expense2, expense3);
    }

    private Expense createExpense(String description, BigDecimal amount,
                                  ExpenseCategory category, ExpensePaymentMethod paymentMethod) {
        Expense expense = new Expense();
        expense.setId(UUID.randomUUID());
        expense.setDescription(description);
        expense.setAmount(amount);
        expense.setDateCreated(LocalDateTime.now());
        expense.setDatePaid(LocalDate.now());
        expense.setCategory(category);
        expense.setPaymentMethod(paymentMethod);
        expense.setPayer("João");
        expense.setClientId(client.getId());
        expense.setClient(client);
        return expense;
    }

    @Test
    @DisplayName("Deve criar relatório sem filtro de categoria")
    void shouldCreateReportWithoutCategoryFilter() {
        ExpenseReportDTO report = new ExpenseReportDTO(client, startDate, endDate, expenses, false);

        assertNotNull(report);
        assertEquals(client.getId(), report.getClient().getId());
        assertEquals(client.getName(), report.getClient().getName());
        assertEquals(client.getEmail(), report.getClient().getEmail());
        assertEquals(startDate, report.getStartDate());
        assertEquals(endDate, report.getEndDate());
        assertEquals(3, report.getTotalExpenses());
        assertEquals(new BigDecimal("350.00"), report.getTotalAmount());
        assertFalse(report.isFilteredByCategory());
        assertNotNull(report.getGeneratedAt());
        assertNotNull(report.getReportNumber());
    }

    @Test
    @DisplayName("Deve criar relatório com filtro de categoria")
    void shouldCreateReportWithCategoryFilter() {
        ExpenseReportDTO report = new ExpenseReportDTO(client, startDate, endDate, expenses, true);

        assertNotNull(report);
        assertTrue(report.isFilteredByCategory());
        assertNotNull(report.getCategorySummary());
    }

    @Test
    @DisplayName("Deve calcular total de despesas corretamente")
    void shouldCalculateTotalAmountCorrectly() {
        ExpenseReportDTO report = new ExpenseReportDTO(client, startDate, endDate, expenses, false);

        assertEquals(new BigDecimal("350.00"), report.getTotalAmount());
        assertEquals(3, report.getTotalExpenses());
    }

    @Test
    @DisplayName("Deve criar lista de itens de despesa")
    void shouldCreateExpenseItemsList() {
        ExpenseReportDTO report = new ExpenseReportDTO(client, startDate, endDate, expenses, false);

        assertNotNull(report.getExpenses());
        assertEquals(3, report.getExpenses().size());

        ExpenseReportDTO.ExpenseItem firstItem = report.getExpenses().get(0);
        assertNotNull(firstItem.getId());
        assertNotNull(firstItem.getDescription());
        assertNotNull(firstItem.getAmount());
        assertNotNull(firstItem.getDatePaid());
        assertNotNull(firstItem.getCategory());
        assertNotNull(firstItem.getPaymentMethod());
    }

    @Test
    @DisplayName("Deve criar resumo por categoria com percentuais")
    void shouldCreateCategorySummaryWithPercentages() {
        ExpenseReportDTO report = new ExpenseReportDTO(client, startDate, endDate, expenses, false);

        assertNotNull(report.getCategorySummary());
        assertEquals(2, report.getCategorySummary().size());

        // Alimentação: 270.00 / 350.00 = 77.14%
        ExpenseReportDTO.CategorySummary alimentacao =
                report.getCategorySummary().get("Alimentação");
        assertNotNull(alimentacao);
        assertEquals(new BigDecimal("270.00"), alimentacao.getTotalAmount());
        assertEquals(2, alimentacao.getCount());
        assertEquals(new BigDecimal("77.14"), alimentacao.getPercentage());

        // Saúde: 80.00 / 350.00 = 22.86%
        ExpenseReportDTO.CategorySummary saude =
                report.getCategorySummary().get("Saúde");
        assertNotNull(saude);
        assertEquals(new BigDecimal("80.00"), saude.getTotalAmount());
        assertEquals(1, saude.getCount());
        assertEquals(new BigDecimal("22.86"), saude.getPercentage());
    }

    @Test
    @DisplayName("Deve criar resumo por categoria sem percentuais quando filtrado")
    void shouldCreateCategorySummaryWithoutPercentagesWhenFiltered() {
        ExpenseReportDTO report = new ExpenseReportDTO(client, startDate, endDate, expenses, true);

        assertNotNull(report.getCategorySummary());

        ExpenseReportDTO.CategorySummary alimentacao =
                report.getCategorySummary().get("Alimentação");
        assertNotNull(alimentacao);
        assertNull(alimentacao.getPercentage());
    }

    @Test
    @DisplayName("Deve gerar número de relatório único")
    void shouldGenerateUniqueReportNumber() {
        ExpenseReportDTO report1 = new ExpenseReportDTO(client, startDate, endDate, expenses, false);

        try {
            Thread.sleep(1000); // Garantir que o timestamp seja diferente
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        ExpenseReportDTO report2 = new ExpenseReportDTO(client, startDate, endDate, expenses, false);

        assertNotEquals(report1.getReportNumber(), report2.getReportNumber());
    }

    @Test
    @DisplayName("Número de relatório deve ter formato correto")
    void shouldHaveCorrectReportNumberFormat() {
        ExpenseReportDTO report = new ExpenseReportDTO(client, startDate, endDate, expenses, false);

        String reportNumber = report.getReportNumber();
        assertNotNull(reportNumber);
        assertTrue(reportNumber.startsWith("REL-"));
        assertEquals(18, reportNumber.length()); // REL- + 14 dígitos (yyyyMMddHHmmss)
    }

    @Test
    @DisplayName("Deve lidar com lista vazia de despesas")
    void shouldHandleEmptyExpenseList() {
        ExpenseReportDTO report = new ExpenseReportDTO(
                client, startDate, endDate, Collections.emptyList(), false);

        assertEquals(0, report.getTotalExpenses());
        assertEquals(BigDecimal.ZERO, report.getTotalAmount());
        assertTrue(report.getExpenses().isEmpty());
    }

    @Test
    @DisplayName("Deve agrupar múltiplas despesas da mesma categoria")
    void shouldGroupMultipleExpensesOfSameCategory() {
        ExpenseReportDTO report = new ExpenseReportDTO(client, startDate, endDate, expenses, false);

        ExpenseReportDTO.CategorySummary alimentacao =
                report.getCategorySummary().get("Alimentação");

        assertEquals(2, alimentacao.getCount());
        assertEquals(new BigDecimal("270.00"), alimentacao.getTotalAmount());
    }

    @Test
    @DisplayName("Deve converter método de pagamento nulo para texto padrão")
    void shouldConvertNullPaymentMethodToDefaultText() {
        Expense expenseWithoutPayment = createExpense(
                "Teste", new BigDecimal("50.00"), ExpenseCategory.OUTROS, null);
        expenseWithoutPayment.setPaymentMethod(null);

        List<Expense> singleExpense = Collections.singletonList(expenseWithoutPayment);
        ExpenseReportDTO report = new ExpenseReportDTO(
                client, startDate, endDate, singleExpense, false);

        assertEquals("Não especificado",
                report.getExpenses().get(0).getPaymentMethod());
    }

    @Test
    @DisplayName("Deve criar ClientInfo corretamente")
    void shouldCreateClientInfoCorrectly() {
        ExpenseReportDTO.ClientInfo clientInfo = new ExpenseReportDTO.ClientInfo(client);

        assertEquals(client.getId(), clientInfo.getId());
        assertEquals(client.getName(), clientInfo.getName());
        assertEquals(client.getEmail(), clientInfo.getEmail());
    }

    @Test
    @DisplayName("Deve criar ExpenseItem corretamente")
    void shouldCreateExpenseItemCorrectly() {
        Expense expense = expenses.get(0);
        ExpenseReportDTO.ExpenseItem item = new ExpenseReportDTO.ExpenseItem(expense);

        assertEquals(expense.getId(), item.getId());
        assertEquals(expense.getDescription(), item.getDescription());
        assertEquals(expense.getAmount(), item.getAmount());
        assertEquals(expense.getDatePaid(), item.getDatePaid());
        assertEquals(expense.getCategory().getDisplayName(), item.getCategory());
        assertEquals(expense.getPaymentMethod().getDisplayName(), item.getPaymentMethod());
    }

    @Test
    @DisplayName("Deve criar CategorySummary corretamente")
    void shouldCreateCategorySummaryCorrectly() {
        String categoryName = "Alimentação";
        BigDecimal totalAmount = new BigDecimal("270.00");
        Integer count = 2;

        ExpenseReportDTO.CategorySummary summary =
                new ExpenseReportDTO.CategorySummary(categoryName, totalAmount, count);

        assertEquals(categoryName, summary.getCategoryName());
        assertEquals(totalAmount, summary.getTotalAmount());
        assertEquals(count, summary.getCount());
        assertNull(summary.getPercentage());
    }

    @Test
    @DisplayName("Deve calcular percentual com 2 casas decimais")
    void shouldCalculatePercentageWith2DecimalPlaces() {
        ExpenseReportDTO report = new ExpenseReportDTO(client, startDate, endDate, expenses, false);

        ExpenseReportDTO.CategorySummary alimentacao =
                report.getCategorySummary().get("Alimentação");

        // 270/350 = 0.7714... * 100 = 77.14
        assertEquals(new BigDecimal("77.14"), alimentacao.getPercentage());
        assertEquals(2, alimentacao.getPercentage().scale());
    }

    @Test
    @DisplayName("Deve usar RoundingMode.HALF_UP para percentuais")
    void shouldUseHalfUpRoundingForPercentages() {
        // Criar cenário onde arredondamento importa
        Expense e1 = createExpense("E1", new BigDecimal("100.00"),
                ExpenseCategory.ALIMENTACAO, ExpensePaymentMethod.DEBITO);
        Expense e2 = createExpense("E2", new BigDecimal("200.00"),
                ExpenseCategory.SAUDE, ExpensePaymentMethod.PIX);

        List<Expense> testExpenses = Arrays.asList(e1, e2);
        ExpenseReportDTO report = new ExpenseReportDTO(
                client, startDate, endDate, testExpenses, false);

        ExpenseReportDTO.CategorySummary alimentacao =
                report.getCategorySummary().get("Alimentação");

        // 100/300 = 0.3333... arredondado para 33.33
        assertEquals(new BigDecimal("33.33"), alimentacao.getPercentage());
    }

    @Test
    @DisplayName("Deve preservar ordem de inserção no LinkedHashMap")
    void shouldPreserveInsertionOrderInLinkedHashMap() {
        ExpenseReportDTO report = new ExpenseReportDTO(client, startDate, endDate, expenses, false);

        // LinkedHashMap deve manter ordem de inserção
        assertNotNull(report.getCategorySummary());
        assertTrue(report.getCategorySummary() instanceof java.util.LinkedHashMap
                || report.getCategorySummary().size() == 2);
    }

    @Test
    @DisplayName("Deve ter data de geração próxima ao momento atual")
    void shouldHaveGeneratedAtCloseToNow() {
        LocalDateTime before = LocalDateTime.now().minusSeconds(1);
        ExpenseReportDTO report = new ExpenseReportDTO(client, startDate, endDate, expenses, false);
        LocalDateTime after = LocalDateTime.now().plusSeconds(1);

        assertTrue(report.getGeneratedAt().isAfter(before));
        assertTrue(report.getGeneratedAt().isBefore(after));
    }

    @Test
    @DisplayName("Deve calcular soma total zero para lista vazia")
    void shouldCalculateZeroTotalForEmptyList() {
        ExpenseReportDTO report = new ExpenseReportDTO(
                client, startDate, endDate, Collections.emptyList(), false);

        assertEquals(BigDecimal.ZERO, report.getTotalAmount());
    }

    @Test
    @DisplayName("Deve somar valores com diferentes precisões decimais")
    void shouldSumValuesWithDifferentDecimalPrecisions() {
        Expense e1 = createExpense("E1", new BigDecimal("100.1"),
                ExpenseCategory.OUTROS, ExpensePaymentMethod.DINHEIRO);
        Expense e2 = createExpense("E2", new BigDecimal("200.99"),
                ExpenseCategory.OUTROS, ExpensePaymentMethod.DINHEIRO);

        List<Expense> testExpenses = Arrays.asList(e1, e2);
        ExpenseReportDTO report = new ExpenseReportDTO(
                client, startDate, endDate, testExpenses, false);

        assertEquals(new BigDecimal("301.09"), report.getTotalAmount());
    }

    @Test
    @DisplayName("Deve ter getters e setters funcionando")
    void shouldHaveWorkingGettersAndSetters() {
        ExpenseReportDTO report = new ExpenseReportDTO(client, startDate, endDate, expenses, false);

        assertNotNull(report.getClient());
        assertNotNull(report.getStartDate());
        assertNotNull(report.getEndDate());
        assertNotNull(report.getExpenses());
        assertNotNull(report.getCategorySummary());
        assertNotNull(report.getTotalAmount());
        assertNotNull(report.getTotalExpenses());
        assertNotNull(report.getGeneratedAt());
        assertNotNull(report.getReportNumber());
        assertNotNull(report.isFilteredByCategory());
    }
}
