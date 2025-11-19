package com.nassau.gerenciador_de_renda.expense.dto;

import com.nassau.gerenciador_de_renda.api.expense.dto.ExpenseUpdateDTO;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ExpenseUpdateDTOTest {

    private Validator validator;
    private ExpenseUpdateDTO updateDTO;

    @BeforeEach
    void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
        updateDTO = new ExpenseUpdateDTO();
    }

    @Test
    @DisplayName("Deve criar DTO vazio sem erros de validação")
    void shouldCreateEmptyDTOWithoutValidationErrors() {
        Set<ConstraintViolation<ExpenseUpdateDTO>> violations = validator.validate(updateDTO);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve aceitar descrição válida")
    void shouldAcceptValidDescription() {
        updateDTO.setDescription("Supermercado");

        Set<ConstraintViolation<ExpenseUpdateDTO>> violations = validator.validate(updateDTO);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve rejeitar descrição com mais de 255 caracteres")
    void shouldRejectDescriptionOver255Characters() {
        String longDescription = "a".repeat(256);
        updateDTO.setDescription(longDescription);

        Set<ConstraintViolation<ExpenseUpdateDTO>> violations = validator.validate(updateDTO);

        assertFalse(violations.isEmpty());
        assertTrue(violations.stream()
                .anyMatch(v -> v.getMessage().contains("255 caracteres")));
    }

    @Test
    @DisplayName("Deve aceitar descrição com exatamente 255 caracteres")
    void shouldAcceptDescriptionWith255Characters() {
        String maxDescription = "a".repeat(255);
        updateDTO.setDescription(maxDescription);

        Set<ConstraintViolation<ExpenseUpdateDTO>> violations = validator.validate(updateDTO);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve aceitar valor válido")
    void shouldAcceptValidAmount() {
        updateDTO.setAmount(new BigDecimal("150.00"));

        Set<ConstraintViolation<ExpenseUpdateDTO>> violations = validator.validate(updateDTO);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve rejeitar valor zero")
    void shouldRejectZeroAmount() {
        updateDTO.setAmount(new BigDecimal("0.00"));

        Set<ConstraintViolation<ExpenseUpdateDTO>> violations = validator.validate(updateDTO);

        assertFalse(violations.isEmpty());
        assertTrue(violations.stream()
                .anyMatch(v -> v.getMessage().contains("maior que zero")));
    }

    @Test
    @DisplayName("Deve rejeitar valor negativo")
    void shouldRejectNegativeAmount() {
        updateDTO.setAmount(new BigDecimal("-10.00"));

        Set<ConstraintViolation<ExpenseUpdateDTO>> violations = validator.validate(updateDTO);

        assertFalse(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve aceitar valor mínimo válido")
    void shouldAcceptMinimumValidAmount() {
        updateDTO.setAmount(new BigDecimal("0.01"));

        Set<ConstraintViolation<ExpenseUpdateDTO>> violations = validator.validate(updateDTO);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve rejeitar valor com mais de 2 casas decimais")
    void shouldRejectAmountWithMoreThan2DecimalPlaces() {
        updateDTO.setAmount(new BigDecimal("150.123"));

        Set<ConstraintViolation<ExpenseUpdateDTO>> violations = validator.validate(updateDTO);

        assertFalse(violations.isEmpty());
        assertTrue(violations.stream()
                .anyMatch(v -> v.getMessage().contains("2 decimais")));
    }

    @Test
    @DisplayName("Deve rejeitar valor com mais de 15 dígitos inteiros")
    void shouldRejectAmountWithMoreThan15IntegerDigits() {
        updateDTO.setAmount(new BigDecimal("1234567890123456.00"));

        Set<ConstraintViolation<ExpenseUpdateDTO>> violations = validator.validate(updateDTO);

        assertFalse(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve aceitar valor com 15 dígitos inteiros e 2 decimais")
    void shouldAcceptAmountWith15IntegerAnd2DecimalDigits() {
        updateDTO.setAmount(new BigDecimal("123456789012345.99"));

        Set<ConstraintViolation<ExpenseUpdateDTO>> violations = validator.validate(updateDTO);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve aceitar data válida")
    void shouldAcceptValidDate() {
        updateDTO.setDatePaid(LocalDate.now());

        Set<ConstraintViolation<ExpenseUpdateDTO>> violations = validator.validate(updateDTO);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve aceitar data passada")
    void shouldAcceptPastDate() {
        updateDTO.setDatePaid(LocalDate.now().minusDays(10));

        Set<ConstraintViolation<ExpenseUpdateDTO>> violations = validator.validate(updateDTO);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve aceitar data futura")
    void shouldAcceptFutureDate() {
        updateDTO.setDatePaid(LocalDate.now().plusDays(10));

        Set<ConstraintViolation<ExpenseUpdateDTO>> violations = validator.validate(updateDTO);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve aceitar todos os campos nulos")
    void shouldAcceptAllNullFields() {
        updateDTO.setDescription(null);
        updateDTO.setAmount(null);
        updateDTO.setDatePaid(null);

        Set<ConstraintViolation<ExpenseUpdateDTO>> violations = validator.validate(updateDTO);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve aceitar atualização parcial - apenas descrição")
    void shouldAcceptPartialUpdateDescription() {
        updateDTO.setDescription("Nova descrição");

        Set<ConstraintViolation<ExpenseUpdateDTO>> violations = validator.validate(updateDTO);

        assertTrue(violations.isEmpty());
        assertNull(updateDTO.getAmount());
        assertNull(updateDTO.getDatePaid());
    }

    @Test
    @DisplayName("Deve aceitar atualização parcial - apenas valor")
    void shouldAcceptPartialUpdateAmount() {
        updateDTO.setAmount(new BigDecimal("200.00"));

        Set<ConstraintViolation<ExpenseUpdateDTO>> violations = validator.validate(updateDTO);

        assertTrue(violations.isEmpty());
        assertNull(updateDTO.getDescription());
        assertNull(updateDTO.getDatePaid());
    }

    @Test
    @DisplayName("Deve aceitar atualização parcial - apenas data")
    void shouldAcceptPartialUpdateDate() {
        updateDTO.setDatePaid(LocalDate.now().plusDays(5));

        Set<ConstraintViolation<ExpenseUpdateDTO>> violations = validator.validate(updateDTO);

        assertTrue(violations.isEmpty());
        assertNull(updateDTO.getDescription());
        assertNull(updateDTO.getAmount());
    }

    @Test
    @DisplayName("Deve aceitar todos os campos preenchidos")
    void shouldAcceptAllFieldsFilled() {
        updateDTO.setDescription("Atualização completa");
        updateDTO.setAmount(new BigDecimal("300.50"));
        updateDTO.setDatePaid(LocalDate.now());

        Set<ConstraintViolation<ExpenseUpdateDTO>> violations = validator.validate(updateDTO);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve validar múltiplas violações simultaneamente")
    void shouldValidateMultipleViolationsSimultaneously() {
        updateDTO.setDescription("a".repeat(300));
        updateDTO.setAmount(new BigDecimal("0.00"));

        Set<ConstraintViolation<ExpenseUpdateDTO>> violations = validator.validate(updateDTO);

        assertFalse(violations.isEmpty());
        assertTrue(violations.size() >= 2);
    }

    @Test
    @DisplayName("Deve ter getters e setters funcionando")
    void shouldHaveWorkingGettersAndSetters() {
        String description = "Test Description";
        BigDecimal amount = new BigDecimal("150.00");
        LocalDate date = LocalDate.now();

        updateDTO.setDescription(description);
        updateDTO.setAmount(amount);
        updateDTO.setDatePaid(date);

        assertEquals(description, updateDTO.getDescription());
        assertEquals(amount, updateDTO.getAmount());
        assertEquals(date, updateDTO.getDatePaid());
    }

    @Test
    @DisplayName("Deve aceitar descrição vazia")
    void shouldAcceptEmptyDescription() {
        updateDTO.setDescription("");

        Set<ConstraintViolation<ExpenseUpdateDTO>> violations = validator.validate(updateDTO);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve aceitar descrição com caracteres especiais")
    void shouldAcceptDescriptionWithSpecialCharacters() {
        updateDTO.setDescription("Compra no Mercado São José - R$ 150,00");

        Set<ConstraintViolation<ExpenseUpdateDTO>> violations = validator.validate(updateDTO);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve manter precisão decimal após set")
    void shouldMaintainDecimalPrecisionAfterSet() {
        BigDecimal amount = new BigDecimal("123.45");
        updateDTO.setAmount(amount);

        assertEquals(0, amount.compareTo(updateDTO.getAmount()));
    }
}
