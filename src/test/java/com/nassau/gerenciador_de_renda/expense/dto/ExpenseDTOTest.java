package com.nassau.gerenciador_de_renda.expense.dto;

import com.nassau.gerenciador_de_renda.api.expense.dto.ExpenseDTO;
import com.nassau.gerenciador_de_renda.api.expense.model.Expense;
import com.nassau.gerenciador_de_renda.api.expense.model.expenseEnum.ExpenseCategory;
import com.nassau.gerenciador_de_renda.api.expense.model.expenseEnum.ExpensePaymentMethod;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ExpenseDTOTest {

    private Expense expense;
    private UUID expenseId;
    private UUID clientId;

    @BeforeEach
    void setUp() {
        expenseId = UUID.randomUUID();
        clientId = UUID.randomUUID();

        expense = new Expense();
        expense.setId(expenseId);
        expense.setDescription("Supermercado");
        expense.setAmount(new BigDecimal("150.00"));
        expense.setDateCreated(LocalDateTime.now());
        expense.setDatePaid(LocalDate.now());
        expense.setCategory(ExpenseCategory.ALIMENTACAO);
        expense.setPaymentMethod(ExpensePaymentMethod.DEBITO);
        expense.setPayer("João Silva");
        expense.setClientId(clientId);
    }

    @Test
    @DisplayName("Deve criar ExpenseDTO a partir de Expense")
    void shouldCreateExpenseDTOFromExpense() {
        ExpenseDTO dto = new ExpenseDTO(expense);

        assertNotNull(dto);
        assertEquals(expense.getId(), dto.getId());
        assertEquals(expense.getDescription(), dto.getDescription());
        assertEquals(expense.getAmount(), dto.getAmount());
        assertEquals(expense.getDateCreated(), dto.getDateCreated());
        assertEquals(expense.getDatePaid(), dto.getDatePaid());
        assertEquals(expense.getCategory(), dto.getCategory());
        assertEquals(expense.getPaymentMethod(), dto.getPaymentMethod());
        assertEquals(expense.getPayer(), dto.getPayer());
    }

    @Test
    @DisplayName("Deve criar ExpenseDTO vazio")
    void shouldCreateEmptyExpenseDTO() {
        ExpenseDTO dto = new ExpenseDTO();

        assertNotNull(dto);
        assertNull(dto.getId());
        assertNull(dto.getDescription());
        assertNull(dto.getAmount());
        assertNull(dto.getDateCreated());
        assertNull(dto.getDatePaid());
        assertNull(dto.getCategory());
        assertNull(dto.getPaymentMethod());
        assertNull(dto.getPayer());
    }

    @Test
    @DisplayName("Deve permitir setters no ExpenseDTO")
    void shouldAllowSettersInExpenseDTO() {
        ExpenseDTO dto = new ExpenseDTO();

        dto.setId(expenseId);
        dto.setDescription("Test");
        dto.setAmount(new BigDecimal("100.00"));
        dto.setDateCreated(LocalDateTime.now());
        dto.setDatePaid(LocalDate.now());
        dto.setCategory(ExpenseCategory.SAUDE);
        dto.setPaymentMethod(ExpensePaymentMethod.PIX);
        dto.setPayer("Maria");

        assertEquals(expenseId, dto.getId());
        assertEquals("Test", dto.getDescription());
        assertEquals(new BigDecimal("100.00"), dto.getAmount());
        assertNotNull(dto.getDateCreated());
        assertNotNull(dto.getDatePaid());
        assertEquals(ExpenseCategory.SAUDE, dto.getCategory());
        assertEquals(ExpensePaymentMethod.PIX, dto.getPaymentMethod());
        assertEquals("Maria", dto.getPayer());
    }

    @Test
    @DisplayName("Deve lidar com valores nulos no Expense")
    void shouldHandleNullValuesInExpense() {
        expense.setDescription(null);
        expense.setPaymentMethod(null);
        expense.setPayer(null);

        ExpenseDTO dto = new ExpenseDTO(expense);

        assertNotNull(dto);
        assertNull(dto.getDescription());
        assertNull(dto.getPaymentMethod());
        assertNull(dto.getPayer());
        assertNotNull(dto.getId());
        assertNotNull(dto.getAmount());
    }

    @Test
    @DisplayName("Deve manter precisão decimal do valor")
    void shouldMaintainDecimalPrecision() {
        expense.setAmount(new BigDecimal("123.45"));

        ExpenseDTO dto = new ExpenseDTO(expense);

        assertEquals(new BigDecimal("123.45"), dto.getAmount());
        assertEquals(0, new BigDecimal("123.45").compareTo(dto.getAmount()));
    }

    @Test
    @DisplayName("Deve copiar todos os enums corretamente")
    void shouldCopyAllEnumsCorrectly() {
        for (ExpenseCategory category : ExpenseCategory.values()) {
            expense.setCategory(category);
            ExpenseDTO dto = new ExpenseDTO(expense);
            assertEquals(category, dto.getCategory());
        }

        for (ExpensePaymentMethod method : ExpensePaymentMethod.values()) {
            expense.setPaymentMethod(method);
            ExpenseDTO dto = new ExpenseDTO(expense);
            assertEquals(method, dto.getPaymentMethod());
        }
    }

    @Test
    @DisplayName("Deve ter toString funcionando (Lombok)")
    void shouldHaveWorkingToString() {
        ExpenseDTO dto = new ExpenseDTO(expense);

        String toString = dto.toString();

        assertNotNull(toString);
        assertTrue(toString.contains("ExpenseDTO"));
    }

    @Test
    @DisplayName("Deve ter equals e hashCode funcionando (Lombok)")
    void shouldHaveWorkingEqualsAndHashCode() {
        ExpenseDTO dto1 = new ExpenseDTO(expense);
        ExpenseDTO dto2 = new ExpenseDTO(expense);

        assertEquals(dto1, dto2);
        assertEquals(dto1.hashCode(), dto2.hashCode());
    }

    @Test
    @DisplayName("Deve permitir modificação após criação")
    void shouldAllowModificationAfterCreation() {
        ExpenseDTO dto = new ExpenseDTO(expense);

        dto.setDescription("Nova descrição");
        dto.setAmount(new BigDecimal("200.00"));

        assertEquals("Nova descrição", dto.getDescription());
        assertEquals(new BigDecimal("200.00"), dto.getAmount());
        assertNotEquals(expense.getDescription(), dto.getDescription());
    }
}
