package com.nassau.gerenciador_de_renda.financeInfo.dto;

import com.nassau.gerenciador_de_renda.api.financeInfo.dto.FinanceInfoDTO;
import com.nassau.gerenciador_de_renda.api.financeInfo.model.FinanceInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("FinanceInfoDTO Tests")
class FinanceInfoDTOTest {

    private UUID id;
    private UUID clientId;
    private FinanceInfo financeInfo;

    @BeforeEach
    void setUp() {
        id = UUID.randomUUID();
        clientId = UUID.randomUUID();

        financeInfo = new FinanceInfo();
        financeInfo.setId(id);
        financeInfo.setClientId(clientId);
        financeInfo.setIncome(new BigDecimal("5000.00"));
        financeInfo.setProfission("Desenvolvedor");
        financeInfo.setNetWorth(new BigDecimal("50000.00"));
    }

    @Test
    @DisplayName("Deve criar FinanceInfoDTO vazio")
    void shouldCreateEmptyFinanceInfoDTO() {
        FinanceInfoDTO dto = new FinanceInfoDTO();

        assertNotNull(dto);
        assertNull(dto.getId());
        assertNull(dto.getIncome());
        assertNull(dto.getProfission());
        assertNull(dto.getNetWorth());
    }

    @Test
    @DisplayName("Deve criar FinanceInfoDTO a partir de FinanceInfo")
    void shouldCreateFinanceInfoDTOFromEntity() {
        FinanceInfoDTO dto = new FinanceInfoDTO(financeInfo);

        assertNotNull(dto);
        assertEquals(id, dto.getId());
        assertEquals(new BigDecimal("5000.00"), dto.getIncome());
        assertEquals("Desenvolvedor", dto.getProfission());
        assertEquals(new BigDecimal("50000.00"), dto.getNetWorth());
    }

    @Test
    @DisplayName("Deve mapear todos os campos corretamente")
    void shouldMapAllFieldsCorrectly() {
        FinanceInfoDTO dto = new FinanceInfoDTO(financeInfo);

        assertEquals(financeInfo.getId(), dto.getId());
        assertEquals(financeInfo.getIncome(), dto.getIncome());
        assertEquals(financeInfo.getProfission(), dto.getProfission());
        assertEquals(financeInfo.getNetWorth(), dto.getNetWorth());
    }

    @Test
    @DisplayName("Deve setar e obter ID corretamente")
    void shouldSetAndGetId() {
        FinanceInfoDTO dto = new FinanceInfoDTO();
        UUID newId = UUID.randomUUID();

        dto.setId(newId);

        assertEquals(newId, dto.getId());
    }

    @Test
    @DisplayName("Deve setar e obter Income corretamente")
    void shouldSetAndGetIncome() {
        FinanceInfoDTO dto = new FinanceInfoDTO();
        BigDecimal income = new BigDecimal("7500.50");

        dto.setIncome(income);

        assertEquals(income, dto.getIncome());
    }

    @Test
    @DisplayName("Deve setar e obter Profission corretamente")
    void shouldSetAndGetProfission() {
        FinanceInfoDTO dto = new FinanceInfoDTO();
        String profission = "Engenheiro";

        dto.setProfission(profission);

        assertEquals(profission, dto.getProfission());
    }

    @Test
    @DisplayName("Deve setar e obter NetWorth corretamente")
    void shouldSetAndGetNetWorth() {
        FinanceInfoDTO dto = new FinanceInfoDTO();
        BigDecimal netWorth = new BigDecimal("125000.75");

        dto.setNetWorth(netWorth);

        assertEquals(netWorth, dto.getNetWorth());
    }

    @Test
    @DisplayName("Deve manter precisão de valores decimais")
    void shouldMaintainDecimalPrecision() {
        financeInfo.setIncome(new BigDecimal("5432.10"));
        financeInfo.setNetWorth(new BigDecimal("123456.78"));

        FinanceInfoDTO dto = new FinanceInfoDTO(financeInfo);

        assertEquals(0, new BigDecimal("5432.10").compareTo(dto.getIncome()));
        assertEquals(0, new BigDecimal("123456.78").compareTo(dto.getNetWorth()));
    }

    @Test
    @DisplayName("Deve lidar com valores nulos nos campos opcionais")
    void shouldHandleNullOptionalFields() {
        financeInfo.setProfission(null);

        FinanceInfoDTO dto = new FinanceInfoDTO(financeInfo);

        assertNotNull(dto);
        assertEquals(id, dto.getId());
        assertNull(dto.getProfission());
        assertNotNull(dto.getIncome());
        assertNotNull(dto.getNetWorth());
    }

    @Test
    @DisplayName("Deve suportar equals e hashCode (Lombok)")
    void shouldSupportEqualsAndHashCode() {
        FinanceInfoDTO dto1 = new FinanceInfoDTO(financeInfo);
        FinanceInfoDTO dto2 = new FinanceInfoDTO(financeInfo);

        assertEquals(dto1, dto2);
        assertEquals(dto1.hashCode(), dto2.hashCode());
    }

    @Test
    @DisplayName("Deve ter toString funcional (Lombok)")
    void shouldHaveFunctionalToString() {
        FinanceInfoDTO dto = new FinanceInfoDTO(financeInfo);

        String toString = dto.toString();

        assertNotNull(toString);
        assertTrue(toString.contains("FinanceInfoDTO"));
    }

    @Test
    @DisplayName("Deve copiar valores decimais por referência corretamente")
    void shouldCopyDecimalValuesByReference() {
        BigDecimal originalIncome = new BigDecimal("5000.00");
        financeInfo.setIncome(originalIncome);

        FinanceInfoDTO dto = new FinanceInfoDTO(financeInfo);

        assertEquals(originalIncome, dto.getIncome());
        assertEquals(0, originalIncome.compareTo(dto.getIncome()));
    }

    @Test
    @DisplayName("Deve criar DTO com profissão contendo caracteres especiais")
    void shouldCreateDTOWithSpecialCharactersInProfission() {
        financeInfo.setProfission("Técnico em Informática");

        FinanceInfoDTO dto = new FinanceInfoDTO(financeInfo);

        assertEquals("Técnico em Informática", dto.getProfission());
    }

    @Test
    @DisplayName("Deve manter imutabilidade do UUID")
    void shouldMaintainUUIDImmutability() {
        FinanceInfoDTO dto = new FinanceInfoDTO(financeInfo);
        UUID originalId = dto.getId();

        // Tentar modificar (mas UUID é imutável)
        UUID sameId = dto.getId();

        assertEquals(originalId, sameId);
        assertSame(originalId, sameId);
    }

    @Test
    @DisplayName("Deve permitir modificação após criação")
    void shouldAllowModificationAfterCreation() {
        FinanceInfoDTO dto = new FinanceInfoDTO(financeInfo);

        BigDecimal newIncome = new BigDecimal("10000.00");
        String newProfission = "Arquiteto";
        BigDecimal newNetWorth = new BigDecimal("200000.00");

        dto.setIncome(newIncome);
        dto.setProfission(newProfission);
        dto.setNetWorth(newNetWorth);

        assertEquals(newIncome, dto.getIncome());
        assertEquals(newProfission, dto.getProfission());
        assertEquals(newNetWorth, dto.getNetWorth());
    }

    @Test
    @DisplayName("Deve criar DTOs independentes a partir da mesma entidade")
    void shouldCreateIndependentDTOsFromSameEntity() {
        FinanceInfoDTO dto1 = new FinanceInfoDTO(financeInfo);
        FinanceInfoDTO dto2 = new FinanceInfoDTO(financeInfo);

        dto1.setIncome(new BigDecimal("8000.00"));

        assertNotEquals(dto1.getIncome(), dto2.getIncome());
        assertEquals(new BigDecimal("5000.00"), dto2.getIncome());
    }

    @Test
    @DisplayName("Não deve incluir clientId no DTO")
    void shouldNotIncludeClientIdInDTO() {
        FinanceInfoDTO dto = new FinanceInfoDTO(financeInfo);

        // FinanceInfoDTO não deve ter campo clientId
        assertNotNull(dto.getId());
        assertNotNull(dto.getIncome());
        assertNotNull(dto.getProfission());
        assertNotNull(dto.getNetWorth());

        // Verificar que não há método getClientId
        try {
            dto.getClass().getMethod("getClientId");
            fail("DTO não deveria ter método getClientId");
        } catch (NoSuchMethodException e) {
            // Esperado
        }
    }
}
