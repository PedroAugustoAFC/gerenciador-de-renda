package com.nassau.gerenciador_de_renda.financeInfo.model;

import com.nassau.gerenciador_de_renda.api.client.model.Client;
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

@DisplayName("FinanceInfo Model Tests")
class FinanceInfoModelTest {

    private Validator validator;
    private FinanceInfo financeInfo;
    private UUID clientId;

    @BeforeEach
    void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();

        clientId = UUID.randomUUID();

        financeInfo = new FinanceInfo();
        financeInfo.setClientId(clientId);
        financeInfo.setIncome(new BigDecimal("5000.00"));
        financeInfo.setProfission("Desenvolvedor");
        financeInfo.setNetWorth(new BigDecimal("50000.00"));
    }

    @Test
    @DisplayName("Deve criar FinanceInfo válido")
    void shouldCreateValidFinanceInfo() {
        Set<ConstraintViolation<FinanceInfo>> violations = validator.validate(financeInfo);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve criar FinanceInfo usando construtor vazio")
    void shouldCreateFinanceInfoUsingNoArgsConstructor() {
        FinanceInfo entity = new FinanceInfo();

        assertNotNull(entity);
        assertNull(entity.getId());
        assertNull(entity.getIncome());
        assertNull(entity.getProfission());
        assertNull(entity.getNetWorth());
        assertNull(entity.getClientId());
        assertNull(entity.getClient());
    }

    @Test
    @DisplayName("Deve criar FinanceInfo usando construtor com todos os argumentos")
    void shouldCreateFinanceInfoUsingAllArgsConstructor() {
        UUID id = UUID.randomUUID();
        BigDecimal income = new BigDecimal("5000.00");
        String profission = "Desenvolvedor";
        BigDecimal netWorth = new BigDecimal("50000.00");
        Client client = new Client();

        FinanceInfo entity = new FinanceInfo(id, income, profission, netWorth, clientId, client);

        assertNotNull(entity);
        assertEquals(id, entity.getId());
        assertEquals(income, entity.getIncome());
        assertEquals(profission, entity.getProfission());
        assertEquals(netWorth, entity.getNetWorth());
        assertEquals(clientId, entity.getClientId());
        assertEquals(client, entity.getClient());
    }

    @Test
    @DisplayName("Deve rejeitar income nulo")
    void shouldRejectNullIncome() {
        financeInfo.setIncome(null);

        Set<ConstraintViolation<FinanceInfo>> violations = validator.validate(financeInfo);

        assertFalse(violations.isEmpty());
        assertTrue(violations.stream()
                .anyMatch(v -> v.getMessage().contains("Renda não pode ser nula")));
    }

    @Test
    @DisplayName("Deve rejeitar netWorth nulo")
    void shouldRejectNullNetWorth() {
        financeInfo.setNetWorth(null);

        Set<ConstraintViolation<FinanceInfo>> violations = validator.validate(financeInfo);

        assertFalse(violations.isEmpty());
        assertTrue(violations.stream()
                .anyMatch(v -> v.getMessage().contains("Patrimônio líquido não pode ser nulo")));
    }

    @Test
    @DisplayName("Deve rejeitar income menor que 0.01")
    void shouldRejectIncomeLessThanMinimum() {
        financeInfo.setIncome(new BigDecimal("0.00"));

        Set<ConstraintViolation<FinanceInfo>> violations = validator.validate(financeInfo);

        assertFalse(violations.isEmpty());
        assertTrue(violations.stream()
                .anyMatch(v -> v.getMessage().contains("Renda deve ser maior ou igual a 0,01")));
    }

    @Test
    @DisplayName("Deve rejeitar income negativo")
    void shouldRejectNegativeIncome() {
        financeInfo.setIncome(new BigDecimal("-100.00"));

        Set<ConstraintViolation<FinanceInfo>> violations = validator.validate(financeInfo);

        assertFalse(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve validar income mínimo de 0.01")
    void shouldValidateMinimumIncomeOf001() {
        financeInfo.setIncome(new BigDecimal("0.01"));

        Set<ConstraintViolation<FinanceInfo>> violations = validator.validate(financeInfo);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve rejeitar income com mais de 15 dígitos inteiros")
    void shouldRejectIncomeWithMoreThan15IntegerDigits() {
        financeInfo.setIncome(new BigDecimal("1234567890123456.00"));

        Set<ConstraintViolation<FinanceInfo>> violations = validator.validate(financeInfo);

        assertFalse(violations.isEmpty());
        assertTrue(violations.stream()
                .anyMatch(v -> v.getMessage().contains("15 dígitos inteiros")));
    }

    @Test
    @DisplayName("Deve rejeitar income com mais de 2 casas decimais")
    void shouldRejectIncomeWithMoreThan2DecimalPlaces() {
        financeInfo.setIncome(new BigDecimal("5000.123"));

        Set<ConstraintViolation<FinanceInfo>> violations = validator.validate(financeInfo);

        assertFalse(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve aceitar profissão nula")
    void shouldAcceptNullProfission() {
        financeInfo.setProfission(null);

        Set<ConstraintViolation<FinanceInfo>> violations = validator.validate(financeInfo);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve validar profissão válida")
    void shouldValidateValidProfission() {
        financeInfo.setProfission("Desenvolvedor");

        Set<ConstraintViolation<FinanceInfo>> violations = validator.validate(financeInfo);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve rejeitar profissão com números")
    void shouldRejectProfissionWithNumbers() {
        financeInfo.setProfission("Dev123");

        Set<ConstraintViolation<FinanceInfo>> violations = validator.validate(financeInfo);

        assertFalse(violations.isEmpty());
        assertTrue(violations.stream()
                .anyMatch(v -> v.getMessage().contains("Profissão deve conter apenas letras")));
    }

    @Test
    @DisplayName("Deve rejeitar profissão com menos de 3 caracteres")
    void shouldRejectProfissionWithLessThan3Characters() {
        financeInfo.setProfission("AB");

        Set<ConstraintViolation<FinanceInfo>> violations = validator.validate(financeInfo);

        assertFalse(violations.isEmpty());
        assertTrue(violations.stream()
                .anyMatch(v -> v.getMessage().contains("Profissão deve ter no mínimo 3 caracteres")));
    }

    @Test
    @DisplayName("Deve validar profissão com 3 caracteres")
    void shouldValidateProfissionWith3Characters() {
        financeInfo.setProfission("Dev");

        Set<ConstraintViolation<FinanceInfo>> violations = validator.validate(financeInfo);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve aceitar profissão com caracteres especiais permitidos")
    void shouldAcceptProfissionWithAllowedSpecialCharacters() {
        financeInfo.setProfission("Técnico em Informática");

        Set<ConstraintViolation<FinanceInfo>> violations = validator.validate(financeInfo);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve aceitar profissão com hífens")
    void shouldAcceptProfissionWithHyphens() {
        financeInfo.setProfission("Web-Designer");

        Set<ConstraintViolation<FinanceInfo>> violations = validator.validate(financeInfo);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve rejeitar profissão com caracteres especiais inválidos")
    void shouldRejectProfissionWithInvalidSpecialCharacters() {
        financeInfo.setProfission("Dev@123");

        Set<ConstraintViolation<FinanceInfo>> violations = validator.validate(financeInfo);

        assertFalse(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve rejeitar netWorth menor que 0.01")
    void shouldRejectNetWorthLessThanMinimum() {
        financeInfo.setNetWorth(new BigDecimal("0.00"));

        Set<ConstraintViolation<FinanceInfo>> violations = validator.validate(financeInfo);

        assertFalse(violations.isEmpty());
        assertTrue(violations.stream()
                .anyMatch(v -> v.getMessage().contains("Patrimônio líquido deve ser maior ou igual a 0,01")));
    }

    @Test
    @DisplayName("Deve rejeitar netWorth negativo")
    void shouldRejectNegativeNetWorth() {
        financeInfo.setNetWorth(new BigDecimal("-1000.00"));

        Set<ConstraintViolation<FinanceInfo>> violations = validator.validate(financeInfo);

        assertFalse(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve validar netWorth mínimo de 0.01")
    void shouldValidateMinimumNetWorthOf001() {
        financeInfo.setNetWorth(new BigDecimal("0.01"));

        Set<ConstraintViolation<FinanceInfo>> violations = validator.validate(financeInfo);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve rejeitar netWorth com mais de 15 dígitos inteiros")
    void shouldRejectNetWorthWithMoreThan15IntegerDigits() {
        financeInfo.setNetWorth(new BigDecimal("1234567890123456.00"));

        Set<ConstraintViolation<FinanceInfo>> violations = validator.validate(financeInfo);

        assertFalse(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve setar e obter ID corretamente")
    void shouldSetAndGetId() {
        UUID id = UUID.randomUUID();
        financeInfo.setId(id);

        assertEquals(id, financeInfo.getId());
    }

    @Test
    @DisplayName("Deve setar e obter Income corretamente")
    void shouldSetAndGetIncome() {
        BigDecimal income = new BigDecimal("7500.50");
        financeInfo.setIncome(income);

        assertEquals(income, financeInfo.getIncome());
    }

    @Test
    @DisplayName("Deve setar e obter Profission corretamente")
    void shouldSetAndGetProfission() {
        String profission = "Engenheiro";
        financeInfo.setProfission(profission);

        assertEquals(profission, financeInfo.getProfission());
    }

    @Test
    @DisplayName("Deve setar e obter NetWorth corretamente")
    void shouldSetAndGetNetWorth() {
        BigDecimal netWorth = new BigDecimal("125000.75");
        financeInfo.setNetWorth(netWorth);

        assertEquals(netWorth, financeInfo.getNetWorth());
    }

    @Test
    @DisplayName("Deve setar e obter ClientId corretamente")
    void shouldSetAndGetClientId() {
        UUID newClientId = UUID.randomUUID();
        financeInfo.setClientId(newClientId);

        assertEquals(newClientId, financeInfo.getClientId());
    }

    @Test
    @DisplayName("Deve setar e obter Client corretamente")
    void shouldSetAndGetClient() {
        Client client = new Client();
        financeInfo.setClient(client);

        assertEquals(client, financeInfo.getClient());
    }

    @Test
    @DisplayName("Deve manter precisão de valores decimais")
    void shouldMaintainDecimalPrecision() {
        financeInfo.setIncome(new BigDecimal("5432.10"));
        financeInfo.setNetWorth(new BigDecimal("123456.78"));

        assertEquals(0, new BigDecimal("5432.10").compareTo(financeInfo.getIncome()));
        assertEquals(0, new BigDecimal("123456.78").compareTo(financeInfo.getNetWorth()));
    }

    @Test
    @DisplayName("Deve suportar equals e hashCode (Lombok)")
    void shouldSupportEqualsAndHashCode() {
        FinanceInfo entity1 = new FinanceInfo();
        entity1.setId(UUID.randomUUID());
        entity1.setIncome(new BigDecimal("5000.00"));
        entity1.setProfission("Desenvolvedor");
        entity1.setNetWorth(new BigDecimal("50000.00"));
        entity1.setClientId(clientId);

        FinanceInfo entity2 = new FinanceInfo();
        entity2.setId(entity1.getId());
        entity2.setIncome(new BigDecimal("5000.00"));
        entity2.setProfission("Desenvolvedor");
        entity2.setNetWorth(new BigDecimal("50000.00"));
        entity2.setClientId(clientId);

        assertEquals(entity1, entity2);
        assertEquals(entity1.hashCode(), entity2.hashCode());
    }

    @Test
    @DisplayName("Deve ter toString funcional (Lombok)")
    void shouldHaveFunctionalToString() {
        String toString = financeInfo.toString();

        assertNotNull(toString);
        assertTrue(toString.contains("FinanceInfo"));
    }

    @Test
    @DisplayName("Deve validar múltiplos campos ao mesmo tempo")
    void shouldValidateMultipleFieldsSimultaneously() {
        financeInfo.setIncome(new BigDecimal("10000.00"));
        financeInfo.setProfission("Arquiteto");
        financeInfo.setNetWorth(new BigDecimal("150000.00"));

        Set<ConstraintViolation<FinanceInfo>> violations = validator.validate(financeInfo);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve rejeitar múltiplos campos inválidos")
    void shouldRejectMultipleInvalidFields() {
        financeInfo.setIncome(new BigDecimal("-100.00"));
        financeInfo.setProfission("AB");
        financeInfo.setNetWorth(new BigDecimal("-1000.00"));

        Set<ConstraintViolation<FinanceInfo>> violations = validator.validate(financeInfo);

        assertFalse(violations.isEmpty());
        assertTrue(violations.size() >= 3); // Pelo menos 3 violações
    }

    @Test
    @DisplayName("Deve ter anotação @Entity")
    void shouldHaveEntityAnnotation() {
        assertTrue(FinanceInfo.class.isAnnotationPresent(jakarta.persistence.Entity.class));
    }

    @Test
    @DisplayName("Deve ter anotação @Table com nome correto")
    void shouldHaveTableAnnotationWithCorrectName() {
        jakarta.persistence.Table tableAnnotation =
                FinanceInfo.class.getAnnotation(jakarta.persistence.Table.class);

        assertNotNull(tableAnnotation);
        assertEquals("tb_finance_info", tableAnnotation.name());
    }

    @Test
    @DisplayName("Deve ter relacionamento OneToOne com Client")
    void shouldHaveOneToOneRelationshipWithClient() throws NoSuchFieldException {
        var clientField = FinanceInfo.class.getDeclaredField("client");

        assertTrue(clientField.isAnnotationPresent(jakarta.persistence.OneToOne.class));
    }

    @Test
    @DisplayName("Deve ter campo client com FetchType.LAZY")
    void shouldHaveClientFieldWithLazyFetch() throws NoSuchFieldException {
        var clientField = FinanceInfo.class.getDeclaredField("client");
        jakarta.persistence.OneToOne oneToOne =
                clientField.getAnnotation(jakarta.persistence.OneToOne.class);

        assertEquals(jakarta.persistence.FetchType.LAZY, oneToOne.fetch());
    }

    @Test
    @DisplayName("Deve ter ID com estratégia de geração UUID")
    void shouldHaveIdWithUUIDGenerationStrategy() throws NoSuchFieldException {
        var idField = FinanceInfo.class.getDeclaredField("id");

        assertTrue(idField.isAnnotationPresent(jakarta.persistence.Id.class));
        assertTrue(idField.isAnnotationPresent(jakarta.persistence.GeneratedValue.class));

        jakarta.persistence.GeneratedValue generatedValue =
                idField.getAnnotation(jakarta.persistence.GeneratedValue.class);

        assertEquals(jakarta.persistence.GenerationType.UUID, generatedValue.strategy());
    }

    @Test
    @DisplayName("Deve ter campo clientId com nullable false")
    void shouldHaveClientIdWithNullableFalse() throws NoSuchFieldException {
        var clientIdField = FinanceInfo.class.getDeclaredField("clientId");
        jakarta.persistence.Column column =
                clientIdField.getAnnotation(jakarta.persistence.Column.class);

        assertNotNull(column);
        assertEquals("client_id", column.name());
        assertFalse(column.nullable());
    }

    @Test
    @DisplayName("Deve ter campo client com JsonIgnore")
    void shouldHaveClientFieldWithJsonIgnore() throws NoSuchFieldException {
        var clientField = FinanceInfo.class.getDeclaredField("client");

        assertTrue(clientField.isAnnotationPresent(
                com.fasterxml.jackson.annotation.JsonIgnore.class));
    }

    @Test
    @DisplayName("Deve ter ID com JsonProperty READ_ONLY")
    void shouldHaveIdWithJsonPropertyReadOnly() throws NoSuchFieldException {
        var idField = FinanceInfo.class.getDeclaredField("id");
        com.fasterxml.jackson.annotation.JsonProperty jsonProperty =
                idField.getAnnotation(com.fasterxml.jackson.annotation.JsonProperty.class);

        assertNotNull(jsonProperty);
        assertEquals(com.fasterxml.jackson.annotation.JsonProperty.Access.READ_ONLY,
                jsonProperty.access());
    }

    @Test
    @DisplayName("Deve ter clientId com JsonProperty READ_ONLY")
    void shouldHaveClientIdWithJsonPropertyReadOnly() throws NoSuchFieldException {
        var clientIdField = FinanceInfo.class.getDeclaredField("clientId");
        com.fasterxml.jackson.annotation.JsonProperty jsonProperty =
                clientIdField.getAnnotation(com.fasterxml.jackson.annotation.JsonProperty.class);

        assertNotNull(jsonProperty);
        assertEquals(com.fasterxml.jackson.annotation.JsonProperty.Access.READ_ONLY,
                jsonProperty.access());
    }

    @Test
    @DisplayName("Deve validar income com valor máximo permitido")
    void shouldValidateIncomeWithMaximumAllowedValue() {
        financeInfo.setIncome(new BigDecimal("999999999999999.99"));

        Set<ConstraintViolation<FinanceInfo>> violations = validator.validate(financeInfo);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve validar netWorth com valor máximo permitido")
    void shouldValidateNetWorthWithMaximumAllowedValue() {
        financeInfo.setNetWorth(new BigDecimal("999999999999999.99"));

        Set<ConstraintViolation<FinanceInfo>> violations = validator.validate(financeInfo);

        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("Deve ter anotação @Data do Lombok")
    void shouldHaveLombokDataAnnotation() {
        assertTrue(FinanceInfo.class.isAnnotationPresent(lombok.Data.class));
    }

    @Test
    @DisplayName("Deve ter anotação @NoArgsConstructor do Lombok")
    void shouldHaveLombokNoArgsConstructorAnnotation() {
        assertTrue(FinanceInfo.class.isAnnotationPresent(lombok.NoArgsConstructor.class));
    }

    @Test
    @DisplayName("Deve ter anotação @AllArgsConstructor do Lombok")
    void shouldHaveLombokAllArgsConstructorAnnotation() {
        assertTrue(FinanceInfo.class.isAnnotationPresent(lombok.AllArgsConstructor.class));
    }
}
