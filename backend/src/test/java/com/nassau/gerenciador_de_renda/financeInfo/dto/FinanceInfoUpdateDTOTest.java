package com.nassau.gerenciador_de_renda.financeInfo.dto;

import com.nassau.gerenciador_de_renda.api.financeInfo.dto.FinanceInfoUpdateDTO;
import com.nassau.gerenciador_de_renda.api.financeInfo.model.FinanceInfo;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("FinanceInfoUpdateDTO Tests")
class FinanceInfoUpdateDTOTest {

    private Validator validator;
    private FinanceInfo financeInfo;

    @BeforeEach
    void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();

        financeInfo = new FinanceInfo();
        financeInfo.setId(UUID.randomUUID());
        financeInfo.setClientId(UUID.randomUUID());
        financeInfo.setIncome(new BigDecimal("5000.00"));
        financeInfo.setProfission("Desenvolvedor");
        financeInfo.setNetWorth(new BigDecimal("50000.00"));
    }

    @Test
    @DisplayName("Deve criar FinanceInfoUpdateDTO vazio")
    void shouldCreateEmptyFinanceInfoUpdateDTO() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO();

        assertNotNull(dto);
        assertNull(dto.getIncome());
        assertNull(dto.getProfission());
        assertNull(dto.getNetWorth());
    }

    @Test
    @DisplayName("Deve criar FinanceInfoUpdateDTO a partir de FinanceInfo")
    void shouldCreateFinanceInfoUpdateDTOFromEntity() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO(financeInfo);

        assertNotNull(dto);
        assertEquals(new BigDecimal("5000.00"), dto.getIncome());
        assertEquals("Desenvolvedor", dto.getProfission());
        assertEquals(new BigDecimal("50000.00"), dto.getNetWorth());
    }

    @Test
    @DisplayName("Deve validar income válido")
    void shouldValidateValidIncome() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO();
        dto.setIncome(new BigDecimal("5000.00"));

        Set<ConstraintViolation<FinanceInfoUpdateDTO>> violations = validator.validate(dto);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve rejeitar income menor que 0.01")
    void shouldRejectIncomeLessThanMinimum() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO();
        dto.setIncome(new BigDecimal("0.00"));

        Set<ConstraintViolation<FinanceInfoUpdateDTO>> violations = validator.validate(dto);

        assertFalse(violations.isEmpty());
        assertTrue(violations.stream()
                .anyMatch(v -> v.getMessage().contains("Renda deve ser maior ou igual a 0,01")));
    }

    @Test
    @DisplayName("Deve rejeitar income negativo")
    void shouldRejectNegativeIncome() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO();
        dto.setIncome(new BigDecimal("-100.00"));

        Set<ConstraintViolation<FinanceInfoUpdateDTO>> violations = validator.validate(dto);

        assertFalse(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve validar income mínimo de 0.01")
    void shouldValidateMinimumIncomeOf001() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO();
        dto.setIncome(new BigDecimal("0.01"));

        Set<ConstraintViolation<FinanceInfoUpdateDTO>> violations = validator.validate(dto);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve rejeitar income com mais de 15 dígitos inteiros")
    void shouldRejectIncomeWithMoreThan15IntegerDigits() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO();
        dto.setIncome(new BigDecimal("1234567890123456.00"));

        Set<ConstraintViolation<FinanceInfoUpdateDTO>> violations = validator.validate(dto);

        assertFalse(violations.isEmpty());
        assertTrue(violations.stream()
                .anyMatch(v -> v.getMessage().contains("15 dígitos inteiros")));
    }

    @Test
    @DisplayName("Deve rejeitar income com mais de 2 casas decimais")
    void shouldRejectIncomeWithMoreThan2DecimalPlaces() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO();
        dto.setIncome(new BigDecimal("5000.123"));

        Set<ConstraintViolation<FinanceInfoUpdateDTO>> violations = validator.validate(dto);

        assertFalse(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve validar profissão válida")
    void shouldValidateValidProfission() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO();
        dto.setProfission("Desenvolvedor");

        Set<ConstraintViolation<FinanceInfoUpdateDTO>> violations = validator.validate(dto);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve rejeitar profissão com números")
    void shouldRejectProfissionWithNumbers() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO();
        dto.setProfission("Dev123");

        Set<ConstraintViolation<FinanceInfoUpdateDTO>> violations = validator.validate(dto);

        assertFalse(violations.isEmpty());
        assertTrue(violations.stream()
                .anyMatch(v -> v.getMessage().contains("Profissão deve conter apenas letras")));
    }

    @Test
    @DisplayName("Deve rejeitar profissão com menos de 3 caracteres")
    void shouldRejectProfissionWithLessThan3Characters() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO();
        dto.setProfission("AB");

        Set<ConstraintViolation<FinanceInfoUpdateDTO>> violations = validator.validate(dto);

        assertFalse(violations.isEmpty());
        assertTrue(violations.stream()
                .anyMatch(v -> v.getMessage().contains("Profissão deve ter no mínimo 3 caracteres")));
    }

    @Test
    @DisplayName("Deve validar profissão com 3 caracteres")
    void shouldValidateProfissionWith3Characters() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO();
        dto.setProfission("Dev");

        Set<ConstraintViolation<FinanceInfoUpdateDTO>> violations = validator.validate(dto);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve aceitar profissão com caracteres especiais permitidos")
    void shouldAcceptProfissionWithAllowedSpecialCharacters() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO();
        dto.setProfission("Técnico em Informática");

        Set<ConstraintViolation<FinanceInfoUpdateDTO>> violations = validator.validate(dto);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve aceitar profissão com hífens")
    void shouldAcceptProfissionWithHyphens() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO();
        dto.setProfission("Web-Designer");

        Set<ConstraintViolation<FinanceInfoUpdateDTO>> violations = validator.validate(dto);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve rejeitar profissão com caracteres especiais inválidos")
    void shouldRejectProfissionWithInvalidSpecialCharacters() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO();
        dto.setProfission("Dev@123");

        Set<ConstraintViolation<FinanceInfoUpdateDTO>> violations = validator.validate(dto);

        assertFalse(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve validar netWorth válido")
    void shouldValidateValidNetWorth() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO();
        dto.setNetWorth(new BigDecimal("50000.00"));

        Set<ConstraintViolation<FinanceInfoUpdateDTO>> violations = validator.validate(dto);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve rejeitar netWorth menor que 0.01")
    void shouldRejectNetWorthLessThanMinimum() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO();
        dto.setNetWorth(new BigDecimal("0.00"));

        Set<ConstraintViolation<FinanceInfoUpdateDTO>> violations = validator.validate(dto);

        assertFalse(violations.isEmpty());
        assertTrue(violations.stream()
                .anyMatch(v -> v.getMessage().contains("Patrimônio líquido deve ser maior ou igual a 0,01")));
    }

    @Test
    @DisplayName("Deve rejeitar netWorth negativo")
    void shouldRejectNegativeNetWorth() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO();
        dto.setNetWorth(new BigDecimal("-1000.00"));

        Set<ConstraintViolation<FinanceInfoUpdateDTO>> violations = validator.validate(dto);

        assertFalse(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve validar netWorth mínimo de 0.01")
    void shouldValidateMinimumNetWorthOf001() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO();
        dto.setNetWorth(new BigDecimal("0.01"));

        Set<ConstraintViolation<FinanceInfoUpdateDTO>> violations = validator.validate(dto);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve rejeitar netWorth com mais de 15 dígitos inteiros")
    void shouldRejectNetWorthWithMoreThan15IntegerDigits() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO();
        dto.setNetWorth(new BigDecimal("1234567890123456.00"));

        Set<ConstraintViolation<FinanceInfoUpdateDTO>> violations = validator.validate(dto);

        assertFalse(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve permitir DTO com todos os campos nulos")
    void shouldAllowDTOWithAllNullFields() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO();

        Set<ConstraintViolation<FinanceInfoUpdateDTO>> violations = validator.validate(dto);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve validar múltiplos campos ao mesmo tempo")
    void shouldValidateMultipleFieldsSimultaneously() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO();
        dto.setIncome(new BigDecimal("7000.00"));
        dto.setProfission("Engenheiro");
        dto.setNetWorth(new BigDecimal("80000.00"));

        Set<ConstraintViolation<FinanceInfoUpdateDTO>> violations = validator.validate(dto);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve rejeitar múltiplos campos inválidos")
    void shouldRejectMultipleInvalidFields() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO();
        dto.setIncome(new BigDecimal("-100.00"));
        dto.setProfission("AB");
        dto.setNetWorth(new BigDecimal("-1000.00"));

        Set<ConstraintViolation<FinanceInfoUpdateDTO>> violations = validator.validate(dto);

        assertFalse(violations.isEmpty());
        assertTrue(violations.size() >= 3); // Pelo menos 3 violações
    }

    @Test
    @DisplayName("Deve manter precisão de valores decimais")
    void shouldMaintainDecimalPrecision() {
        financeInfo.setIncome(new BigDecimal("5432.10"));
        financeInfo.setNetWorth(new BigDecimal("123456.78"));

        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO(financeInfo);

        assertEquals(0, new BigDecimal("5432.10").compareTo(dto.getIncome()));
        assertEquals(0, new BigDecimal("123456.78").compareTo(dto.getNetWorth()));
    }

    @Test
    @DisplayName("Deve setar e obter income corretamente")
    void shouldSetAndGetIncome() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO();
        BigDecimal income = new BigDecimal("12000.00");

        dto.setIncome(income);

        assertEquals(income, dto.getIncome());
    }

    @Test
    @DisplayName("Deve setar e obter profission corretamente")
    void shouldSetAndGetProfission() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO();
        String profission = "Médico";

        dto.setProfission(profission);

        assertEquals(profission, dto.getProfission());
    }

    @Test
    @DisplayName("Deve setar e obter netWorth corretamente")
    void shouldSetAndGetNetWorth() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO();
        BigDecimal netWorth = new BigDecimal("250000.00");

        dto.setNetWorth(netWorth);

        assertEquals(netWorth, dto.getNetWorth());
    }

    @Test
    @DisplayName("Deve suportar equals e hashCode (Lombok)")
    void shouldSupportEqualsAndHashCode() {
        FinanceInfoUpdateDTO dto1 = new FinanceInfoUpdateDTO(financeInfo);
        FinanceInfoUpdateDTO dto2 = new FinanceInfoUpdateDTO(financeInfo);

        assertEquals(dto1, dto2);
        assertEquals(dto1.hashCode(), dto2.hashCode());
    }

    @Test
    @DisplayName("Deve ter toString funcional (Lombok)")
    void shouldHaveFunctionalToString() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO(financeInfo);

        String toString = dto.toString();

        assertNotNull(toString);
        assertTrue(toString.contains("FinanceInfoUpdateDTO"));
    }

    @Test
    @DisplayName("Não deve incluir ID no UpdateDTO")
    void shouldNotIncludeIdInUpdateDTO() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO(financeInfo);

        // FinanceInfoUpdateDTO não deve ter campo id
        try {
            dto.getClass().getMethod("getId");
            fail("UpdateDTO não deveria ter método getId");
        } catch (NoSuchMethodException e) {
            // Esperado
        }
    }

    @Test
    @DisplayName("Não deve incluir clientId no UpdateDTO")
    void shouldNotIncludeClientIdInUpdateDTO() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO(financeInfo);

        // FinanceInfoUpdateDTO não deve ter campo clientId
        try {
            dto.getClass().getMethod("getClientId");
            fail("UpdateDTO não deveria ter método getClientId");
        } catch (NoSuchMethodException e) {
            // Esperado
        }
    }

    @Test
    @DisplayName("Deve validar income com valor máximo permitido")
    void shouldValidateIncomeWithMaximumAllowedValue() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO();
        dto.setIncome(new BigDecimal("999999999999999.99"));

        Set<ConstraintViolation<FinanceInfoUpdateDTO>> violations = validator.validate(dto);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve validar netWorth com valor máximo permitido")
    void shouldValidateNetWorthWithMaximumAllowedValue() {
        FinanceInfoUpdateDTO dto = new FinanceInfoUpdateDTO();
        dto.setNetWorth(new BigDecimal("999999999999999.99"));

        Set<ConstraintViolation<FinanceInfoUpdateDTO>> violations = validator.validate(dto);

        assertTrue(violations.isEmpty());
    }
}
