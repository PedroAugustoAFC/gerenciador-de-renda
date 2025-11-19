package com.nassau.gerenciador_de_renda.expense.model;

import com.nassau.gerenciador_de_renda.api.expense.model.Expense;
import com.nassau.gerenciador_de_renda.api.expense.model.expenseEnum.ExpenseCategory;
import com.nassau.gerenciador_de_renda.api.expense.model.expenseEnum.ExpensePaymentMethod;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ExpenseModelTest {

    private Validator validator;
    private Expense expense;
    private UUID clientId;

    @BeforeEach
    void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();

        clientId = UUID.randomUUID();

        expense = new Expense();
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
    @DisplayName("Deve criar Expense válida")
    void shouldCreateValidExpense() {
        Set<ConstraintViolation<Expense>> violations = validator.validate(expense);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve rejeitar valor nulo")
    void shouldRejectNullAmount() {
        expense.setAmount(null);

        Set<ConstraintViolation<Expense>> violations = validator.validate(expense);

        assertFalse(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve rejeitar valor zero")
    void shouldRejectZeroAmount() {
        expense.setAmount(new BigDecimal("0.00"));

        Set<ConstraintViolation<Expense>> violations = validator.validate(expense);

        assertFalse(violations.isEmpty());
        assertTrue(violations.stream()
                .anyMatch(v -> v.getMessage().contains("maior que zero")));
    }

    @Test
    @DisplayName("Deve rejeitar valor negativo")
    void shouldRejectNegativeAmount() {
        expense.setAmount(new BigDecimal("-50.00"));

        Set<ConstraintViolation<Expense>> violations = validator.validate(expense);

        assertFalse(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve aceitar valor mínimo válido")
    void shouldAcceptMinimumValidAmount() {
        expense.setAmount(new BigDecimal("0.01"));

        Set<ConstraintViolation<Expense>> violations = validator.validate(expense);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve rejeitar data de pagamento nula")
    void shouldRejectNullDatePaid() {
        expense.setDatePaid(null);

        Set<ConstraintViolation<Expense>> violations = validator.validate(expense);

        assertFalse(violations.isEmpty());
        assertTrue(violations.stream()
                .anyMatch(v -> v.getMessage().contains("Data não pode ser vazia")));
    }

    @Test
    @DisplayName("Deve rejeitar categoria nula")
    void shouldRejectNullCategory() {
        expense.setCategory(null);

        Set<ConstraintViolation<Expense>> violations = validator.validate(expense);

        assertFalse(violations.isEmpty());
        assertTrue(violations.stream()
                .anyMatch(v -> v.getMessage().contains("Categoria não pode ser vazia")));
    }

    @Test
    @DisplayName("Deve rejeitar nome do pagador vazio")
    void shouldRejectBlankPayer() {
        expense.setPayer("");

        Set<ConstraintViolation<Expense>> violations = validator.validate(expense);

        assertFalse(violations.isEmpty());
        assertTrue(violations.stream()
                .anyMatch(v -> v.getMessage().contains("Nome do membro da família não pode ser vazio")));
    }

    @Test
    @DisplayName("Deve rejeitar nome do pagador com números")
    void shouldRejectPayerWithNumbers() {
        expense.setPayer("João123");

        Set<ConstraintViolation<Expense>> violations = validator.validate(expense);

        assertFalse(violations.isEmpty());
        assertTrue(violations.stream()
                .anyMatch(v -> v.getMessage().contains("Nome deve conter apenas letras")));
    }

    @Test
    @DisplayName("Deve rejeitar nome do pagador muito curto")
    void shouldRejectTooShortPayer() {
        expense.setPayer("Jo");

        Set<ConstraintViolation<Expense>> violations = validator.validate(expense);

        assertFalse(violations.isEmpty());
        assertTrue(violations.stream()
                .anyMatch(v -> v.getMessage().contains("minimo 3")));
    }

    @Test
    @DisplayName("Deve rejeitar nome do pagador muito longo")
    void shouldRejectTooLongPayer() {
        expense.setPayer("a".repeat(26));

        Set<ConstraintViolation<Expense>> violations = validator.validate(expense);

        assertFalse(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve aceitar nome do pagador com acentos")
    void shouldAcceptPayerWithAccents() {
        expense.setPayer("José María");

        Set<ConstraintViolation<Expense>> violations = validator.validate(expense);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve aceitar nome do pagador com hífen")
    void shouldAcceptPayerWithHyphen() {
        expense.setPayer("Ana-Maria");

        Set<ConstraintViolation<Expense>> violations = validator.validate(expense);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve aceitar nome do pagador com espaços")
    void shouldAcceptPayerWithSpaces() {
        expense.setPayer("João da Silva");

        Set<ConstraintViolation<Expense>> violations = validator.validate(expense);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve rejeitar descrição muito longa")
    void shouldRejectTooLongDescription() {
        expense.setDescription("a".repeat(256));

        Set<ConstraintViolation<Expense>> violations = validator.validate(expense);

        assertFalse(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve aceitar descrição com 255 caracteres")
    void shouldAcceptDescriptionWith255Characters() {
        expense.setDescription("a".repeat(255));

        Set<ConstraintViolation<Expense>> violations = validator.validate(expense);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve aceitar descrição nula")
    void shouldAcceptNullDescription() {
        expense.setDescription(null);

        Set<ConstraintViolation<Expense>> violations = validator.validate(expense);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve converter categoria de String")
    void shouldConvertCategoryFromString() {
        expense.setCategoryFromString("Saúde");

        assertEquals(ExpenseCategory.SAUDE, expense.getCategory());
    }

    @Test
    @DisplayName("Deve lançar exceção ao converter categoria inválida")
    void shouldThrowExceptionWhenConvertingInvalidCategory() {
        assertThrows(IllegalArgumentException.class,
                () -> expense.setCategoryFromString("Categoria Inválida"));
    }

    @Test
    @DisplayName("Deve retornar display name da categoria")
    void shouldReturnCategoryDisplayName() {
        expense.setCategory(ExpenseCategory.TRANSPORTE);

        assertEquals("Transporte", expense.getCategoryDisplayName());
    }

    @Test
    @DisplayName("Deve retornar null quando categoria é nula")
    void shouldReturnNullWhenCategoryIsNull() {
        expense.setCategory(null);

        assertNull(expense.getCategoryDisplayName());
    }

    @Test
    @DisplayName("Deve ter ID gerado automaticamente")
    void shouldHaveAutoGeneratedId() {
        // ID não deve ser setado manualmente, é READ_ONLY
        assertNull(expense.getId());
    }

    @Test
    @DisplayName("Deve manter precisão decimal")
    void shouldMaintainDecimalPrecision() {
        BigDecimal amount = new BigDecimal("123.45");
        expense.setAmount(amount);

        assertEquals(0, amount.compareTo(expense.getAmount()));
    }

    @Test
    @DisplayName("Deve aceitar todas as categorias válidas")
    void shouldAcceptAllValidCategories() {
        for (ExpenseCategory category : ExpenseCategory.values()) {
            expense.setCategory(category);
            Set<ConstraintViolation<Expense>> violations = validator.validate(expense);
            assertTrue(violations.isEmpty(),
                    "Falhou para categoria: " + category.getDisplayName());
        }
    }

    @Test
    @DisplayName("Deve aceitar todos os métodos de pagamento válidos")
    void shouldAcceptAllValidPaymentMethods() {
        for (ExpensePaymentMethod method : ExpensePaymentMethod.values()) {
            expense.setPaymentMethod(method);
            Set<ConstraintViolation<Expense>> violations = validator.validate(expense);
            assertTrue(violations.isEmpty(),
                    "Falhou para método: " + method.getDisplayName());
        }
    }

    @Test
    @DisplayName("Deve rejeitar valor com mais de 15 dígitos inteiros")
    void shouldRejectAmountWithMoreThan15IntegerDigits() {
        expense.setAmount(new BigDecimal("1234567890123456.00"));

        Set<ConstraintViolation<Expense>> violations = validator.validate(expense);

        assertFalse(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve rejeitar valor com mais de 2 casas decimais")
    void shouldRejectAmountWithMoreThan2DecimalPlaces() {
        expense.setAmount(new BigDecimal("150.123"));

        Set<ConstraintViolation<Expense>> violations = validator.validate(expense);

        assertFalse(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve aceitar data de criação nula temporariamente")
    void shouldAcceptNullDateCreatedTemporarily() {
        expense.setDateCreated(null);
        // dateCreated é setado no service antes de salvar
        assertNull(expense.getDateCreated());
    }

    @Test
    @DisplayName("Deve ter todos os getters e setters funcionando")
    void shouldHaveAllGettersAndSettersWorking() {
        UUID id = UUID.randomUUID();
        expense.setId(id);

        assertEquals(id, expense.getId());
        assertEquals("Supermercado", expense.getDescription());
        assertEquals(new BigDecimal("150.00"), expense.getAmount());
        assertNotNull(expense.getDateCreated());
        assertNotNull(expense.getDatePaid());
        assertEquals(ExpenseCategory.ALIMENTACAO, expense.getCategory());
        assertEquals(ExpensePaymentMethod.DEBITO, expense.getPaymentMethod());
        assertEquals("João Silva", expense.getPayer());
        assertEquals(clientId, expense.getClientId());
    }

    @Test
    @DisplayName("Deve validar múltiplas violações simultaneamente")
    void shouldValidateMultipleViolationsSimultaneously() {
        expense.setAmount(null);
        expense.setDatePaid(null);
        expense.setCategory(null);
        expense.setPayer("");

        Set<ConstraintViolation<Expense>> violations = validator.validate(expense);

        assertTrue(violations.size() >= 4);
    }

    @Test
    @DisplayName("Deve aceitar nome com tamanho mínimo")
    void shouldAcceptMinimumNameLength() {
        expense.setPayer("Ana");

        Set<ConstraintViolation<Expense>> violations = validator.validate(expense);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve aceitar nome com tamanho máximo")
    void shouldAcceptMaximumNameLength() {
        expense.setPayer("a".repeat(25));

        Set<ConstraintViolation<Expense>> violations = validator.validate(expense);

        assertTrue(violations.isEmpty());
    }
}
