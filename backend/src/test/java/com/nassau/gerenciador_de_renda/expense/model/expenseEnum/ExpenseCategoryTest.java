package com.nassau.gerenciador_de_renda.expense.model.expenseEnum;

import com.nassau.gerenciador_de_renda.api.expense.model.expenseEnum.ExpenseCategory;
import com.nassau.gerenciador_de_renda.api.expense.model.expenseEnum.ExpensePaymentMethod;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.*;

class ExpenseCategoryTest {

    @Test
    @DisplayName("Deve ter 18 categorias")
    void shouldHave18Categories() {
        assertEquals(18, ExpenseCategory.values().length);
    }

    @Test
    @DisplayName("Deve retornar categoria a partir do display name")
    void shouldReturnCategoryFromDisplayName() {
        ExpenseCategory category = ExpenseCategory.fromDisplayName("Alimentação");

        assertEquals(ExpenseCategory.ALIMENTACAO, category);
    }

    @Test
    @DisplayName("Deve retornar display name correto")
    void shouldReturnCorrectDisplayName() {
        assertEquals("Alimentação", ExpenseCategory.ALIMENTACAO.getDisplayName());
        assertEquals("Saúde", ExpenseCategory.SAUDE.getDisplayName());
        assertEquals("Moradia", ExpenseCategory.MORADIA.getDisplayName());
    }

    @Test
    @DisplayName("Deve lançar exceção para categoria inválida")
    void shouldThrowExceptionForInvalidCategory() {
        Exception exception = assertThrows(IllegalArgumentException.class,
                () -> ExpenseCategory.fromDisplayName("Categoria Inexistente"));

        assertTrue(exception.getMessage().contains("Categoria inválida"));
    }

    @Test
    @DisplayName("Deve lançar exceção para categoria nula")
    void shouldThrowExceptionForNullCategory() {
        assertThrows(Exception.class,
                () -> ExpenseCategory.fromDisplayName(null));
    }

    @ParameterizedTest
    @EnumSource(ExpenseCategory.class)
    @DisplayName("Deve ter display name não nulo para todas as categorias")
    void shouldHaveNonNullDisplayNameForAllCategories(ExpenseCategory category) {
        assertNotNull(category.getDisplayName());
        assertFalse(category.getDisplayName().isEmpty());
    }

    @ParameterizedTest
    @EnumSource(ExpenseCategory.class)
    @DisplayName("Deve converter de e para display name corretamente")
    void shouldConvertFromAndToDisplayNameCorrectly(ExpenseCategory category) {
        String displayName = category.getDisplayName();
        ExpenseCategory converted = ExpenseCategory.fromDisplayName(displayName);

        assertEquals(category, converted);
    }

    @Test
    @DisplayName("Deve retornar NENHUM corretamente")
    void shouldReturnNoneCorrectly() {
        ExpenseCategory category = ExpenseCategory.fromDisplayName("Nenhum");

        assertEquals(ExpenseCategory.NENHUM, category);
        assertEquals("Nenhum", category.getDisplayName());
    }

    @Test
    @DisplayName("Deve retornar OUTROS corretamente")
    void shouldReturnOthersCorrectly() {
        ExpenseCategory category = ExpenseCategory.fromDisplayName("Outros");

        assertEquals(ExpenseCategory.OUTROS, category);
        assertEquals("Outros", category.getDisplayName());
    }

    @Test
    @DisplayName("Deve diferenciar maiúsculas e minúsculas")
    void shouldBeCaseSensitive() {
        assertThrows(IllegalArgumentException.class,
                () -> ExpenseCategory.fromDisplayName("alimentação")); // minúscula

        assertThrows(IllegalArgumentException.class,
                () -> ExpenseCategory.fromDisplayName("ALIMENTAÇÃO")); // maiúscula
    }

    @Test
    @DisplayName("Deve ter todas as categorias essenciais")
    void shouldHaveAllEssentialCategories() {
        assertNotNull(ExpenseCategory.MORADIA);
        assertNotNull(ExpenseCategory.ALIMENTACAO);
        assertNotNull(ExpenseCategory.SAUDE);
        assertNotNull(ExpenseCategory.TRANSPORTE);
        assertNotNull(ExpenseCategory.EDUCACAO);
    }

    @Test
    @DisplayName("Deve ter categorias não essenciais")
    void shouldHaveNonEssentialCategories() {
        assertNotNull(ExpenseCategory.LAZER);
        assertNotNull(ExpenseCategory.HOBBIES_ESPORTES);
        assertNotNull(ExpenseCategory.PRESENTES);
        assertNotNull(ExpenseCategory.BELEZA_CUIDADOS);
    }

    @Test
    @DisplayName("Display names devem ter acentuação correta")
    void shouldHaveCorrectAccentuation() {
        assertEquals("Serviços básicos", ExpenseCategory.SERVICOS_BASICOS.getDisplayName());
        assertEquals("Comunicação básica", ExpenseCategory.COMUNICACAO_BASICA.getDisplayName());
        assertEquals("Impostos e taxas obrigatórias", ExpenseCategory.IMPOSTOS_TAXAS.getDisplayName());
    }
}

class ExpensePaymentMethodTest {

    @Test
    @DisplayName("Deve ter 13 métodos de pagamento")
    void shouldHave13PaymentMethods() {
        assertEquals(13, ExpensePaymentMethod.values().length);
    }

    @Test
    @DisplayName("Deve retornar método de pagamento a partir do display name")
    void shouldReturnPaymentMethodFromDisplayName() {
        ExpensePaymentMethod method = ExpensePaymentMethod.fromDisplayName("PIX");

        assertEquals(ExpensePaymentMethod.PIX, method);
    }

    @Test
    @DisplayName("Deve retornar display name correto")
    void shouldReturnCorrectDisplayName() {
        assertEquals("Dinheiro", ExpensePaymentMethod.DINHEIRO.getDisplayName());
        assertEquals("Débito", ExpensePaymentMethod.DEBITO.getDisplayName());
        assertEquals("PIX", ExpensePaymentMethod.PIX.getDisplayName());
    }

    @Test
    @DisplayName("Deve lançar exceção para método de pagamento inválido")
    void shouldThrowExceptionForInvalidPaymentMethod() {
        Exception exception = assertThrows(IllegalArgumentException.class,
                () -> ExpensePaymentMethod.fromDisplayName("Método Inexistente"));

        assertTrue(exception.getMessage().contains("Método de pagamento inválido"));
    }

    @Test
    @DisplayName("Deve lançar exceção para método nulo")
    void shouldThrowExceptionForNullMethod() {
        assertThrows(Exception.class,
                () -> ExpensePaymentMethod.fromDisplayName(null));
    }

    @ParameterizedTest
    @EnumSource(ExpensePaymentMethod.class)
    @DisplayName("Deve ter display name não nulo para todos os métodos")
    void shouldHaveNonNullDisplayNameForAllMethods(ExpensePaymentMethod method) {
        assertNotNull(method.getDisplayName());
        assertFalse(method.getDisplayName().isEmpty());
    }

    @ParameterizedTest
    @EnumSource(ExpensePaymentMethod.class)
    @DisplayName("Deve converter de e para display name corretamente")
    void shouldConvertFromAndToDisplayNameCorrectly(ExpensePaymentMethod method) {
        String displayName = method.getDisplayName();
        ExpensePaymentMethod converted = ExpensePaymentMethod.fromDisplayName(displayName);

        assertEquals(method, converted);
    }

    @Test
    @DisplayName("Deve ter métodos tradicionais")
    void shouldHaveTraditionalMethods() {
        assertNotNull(ExpensePaymentMethod.DINHEIRO);
        assertNotNull(ExpensePaymentMethod.DEBITO);
        assertNotNull(ExpensePaymentMethod.CHEQUE);
        assertNotNull(ExpensePaymentMethod.BOLETO);
    }

    @Test
    @DisplayName("Deve ter métodos modernos")
    void shouldHaveModernMethods() {
        assertNotNull(ExpensePaymentMethod.PIX);
        assertNotNull(ExpensePaymentMethod.CRIPTOMOEDA);
        assertNotNull(ExpensePaymentMethod.TRANSFERENCIA_BANCARIA);
    }

    @Test
    @DisplayName("Deve ter métodos específicos")
    void shouldHaveSpecificMethods() {
        assertNotNull(ExpensePaymentMethod.VALE_REFEICAO);
        assertNotNull(ExpensePaymentMethod.VALE_ALIMENTACAO);
        assertNotNull(ExpensePaymentMethod.DEBITO_AUTOMATICO);
    }

    @Test
    @DisplayName("Deve ter métodos de crédito diferenciados")
    void shouldHaveDifferentiatedCreditMethods() {
        assertNotNull(ExpensePaymentMethod.CREDITO_VISTA);
        assertNotNull(ExpensePaymentMethod.CREDITO_PARCELADO);
        assertNotEquals(ExpensePaymentMethod.CREDITO_VISTA,
                ExpensePaymentMethod.CREDITO_PARCELADO);
    }

    @Test
    @DisplayName("Display names devem ter acentuação correta")
    void shouldHaveCorrectAccentuation() {
        assertEquals("Débito", ExpensePaymentMethod.DEBITO.getDisplayName());
        assertEquals("Crédito à vista", ExpensePaymentMethod.CREDITO_VISTA.getDisplayName());
        assertEquals("Débito automático", ExpensePaymentMethod.DEBITO_AUTOMATICO.getDisplayName());
        assertEquals("Transferência bancária", ExpensePaymentMethod.TRANSFERENCIA_BANCARIA.getDisplayName());
    }

    @Test
    @DisplayName("Deve diferenciar maiúsculas e minúsculas")
    void shouldBeCaseSensitive() {
        assertThrows(IllegalArgumentException.class,
                () -> ExpensePaymentMethod.fromDisplayName("pix")); // minúscula

        // PIX deve funcionar (como está definido)
        assertDoesNotThrow(() -> ExpensePaymentMethod.fromDisplayName("PIX"));
    }

    @Test
    @DisplayName("Deve retornar OUTROS corretamente")
    void shouldReturnOthersCorrectly() {
        ExpensePaymentMethod method = ExpensePaymentMethod.fromDisplayName("Outros");

        assertEquals(ExpensePaymentMethod.OUTROS, method);
        assertEquals("Outros", method.getDisplayName());
    }

    @Test
    @DisplayName("Deve validar todos os display names únicos")
    void shouldHaveUniqueDisplayNames() {
        ExpensePaymentMethod[] methods = ExpensePaymentMethod.values();

        for (int i = 0; i < methods.length; i++) {
            for (int j = i + 1; j < methods.length; j++) {
                assertNotEquals(methods[i].getDisplayName(), methods[j].getDisplayName(),
                        "Display names devem ser únicos");
            }
        }
    }

    @Test
    @DisplayName("Deve validar que vale refeição e alimentação são diferentes")
    void shouldValidateMealVouchersAreDifferent() {
        assertNotEquals(ExpensePaymentMethod.VALE_REFEICAO,
                ExpensePaymentMethod.VALE_ALIMENTACAO);
        assertNotEquals(ExpensePaymentMethod.VALE_REFEICAO.getDisplayName(),
                ExpensePaymentMethod.VALE_ALIMENTACAO.getDisplayName());
    }
}
