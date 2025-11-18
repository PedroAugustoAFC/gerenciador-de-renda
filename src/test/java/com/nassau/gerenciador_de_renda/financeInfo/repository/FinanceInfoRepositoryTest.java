package com.nassau.gerenciador_de_renda.financeInfo.repository;

import com.nassau.gerenciador_de_renda.api.financeInfo.model.FinanceInfo;
import com.nassau.gerenciador_de_renda.api.financeInfo.repository.FinanceInfoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
@DisplayName("FinanceInfo Repository Tests")
class FinanceInfoRepositoryTest {

    @Autowired
    private FinanceInfoRepository financeInfoRepository;

    @Autowired
    private TestEntityManager entityManager;

    private UUID clientId;
    private FinanceInfo financeInfo;

    @BeforeEach
    void setUp() {
        clientId = UUID.randomUUID();

        financeInfo = new FinanceInfo();
        financeInfo.setClientId(clientId);
        financeInfo.setIncome(new BigDecimal("5000.00"));
        financeInfo.setProfission("Desenvolvedor");
        financeInfo.setNetWorth(new BigDecimal("50000.00"));
    }

    @Test
    @DisplayName("Deve salvar informações financeiras com sucesso")
    void shouldSaveFinanceInfo() {
        FinanceInfo savedFinanceInfo = financeInfoRepository.save(financeInfo);

        assertNotNull(savedFinanceInfo);
        assertNotNull(savedFinanceInfo.getId());
        assertEquals(clientId, savedFinanceInfo.getClientId());
        assertEquals(new BigDecimal("5000.00"), savedFinanceInfo.getIncome());
        assertEquals("Desenvolvedor", savedFinanceInfo.getProfission());
        assertEquals(new BigDecimal("50000.00"), savedFinanceInfo.getNetWorth());
    }

    @Test
    @DisplayName("Deve encontrar informações financeiras por ID do cliente")
    void shouldFindFinanceInfoByClientId() {
        entityManager.persist(financeInfo);
        entityManager.flush();

        Optional<FinanceInfo> found = financeInfoRepository.findByClientId(clientId);

        assertTrue(found.isPresent());
        assertEquals(clientId, found.get().getClientId());
        assertEquals(new BigDecimal("5000.00"), found.get().getIncome());
        assertEquals("Desenvolvedor", found.get().getProfission());
        assertEquals(new BigDecimal("50000.00"), found.get().getNetWorth());
    }

    @Test
    @DisplayName("Deve retornar vazio quando cliente não possui informações financeiras")
    void shouldReturnEmptyWhenClientHasNoFinanceInfo() {
        UUID nonExistentClientId = UUID.randomUUID();

        Optional<FinanceInfo> found = financeInfoRepository.findByClientId(nonExistentClientId);

        assertFalse(found.isPresent());
    }

    @Test
    @DisplayName("Deve atualizar informações financeiras existentes")
    void shouldUpdateExistingFinanceInfo() {
        FinanceInfo savedFinanceInfo = entityManager.persist(financeInfo);
        entityManager.flush();

        savedFinanceInfo.setIncome(new BigDecimal("6000.00"));
        savedFinanceInfo.setProfission("Engenheiro");
        savedFinanceInfo.setNetWorth(new BigDecimal("60000.00"));

        FinanceInfo updatedFinanceInfo = financeInfoRepository.save(savedFinanceInfo);
        entityManager.flush();

        assertEquals(new BigDecimal("6000.00"), updatedFinanceInfo.getIncome());
        assertEquals("Engenheiro", updatedFinanceInfo.getProfission());
        assertEquals(new BigDecimal("60000.00"), updatedFinanceInfo.getNetWorth());
    }

    @Test
    @DisplayName("Deve deletar informações financeiras por ID")
    void shouldDeleteFinanceInfoById() {
        FinanceInfo savedFinanceInfo = entityManager.persist(financeInfo);
        entityManager.flush();

        UUID savedId = savedFinanceInfo.getId();
        financeInfoRepository.deleteById(savedId);
        entityManager.flush();

        Optional<FinanceInfo> deletedFinanceInfo = financeInfoRepository.findById(savedId);
        assertFalse(deletedFinanceInfo.isPresent());
    }

    @Test
    @DisplayName("Deve verificar se informações financeiras existem por ID")
    void shouldCheckIfFinanceInfoExistsById() {
        FinanceInfo savedFinanceInfo = entityManager.persist(financeInfo);
        entityManager.flush();

        boolean exists = financeInfoRepository.existsById(savedFinanceInfo.getId());
        assertTrue(exists);

        boolean notExists = financeInfoRepository.existsById(UUID.randomUUID());
        assertFalse(notExists);
    }

    @Test
    @DisplayName("Deve encontrar informações financeiras por ID")
    void shouldFindFinanceInfoById() {
        FinanceInfo savedFinanceInfo = entityManager.persist(financeInfo);
        entityManager.flush();

        Optional<FinanceInfo> found = financeInfoRepository.findById(savedFinanceInfo.getId());

        assertTrue(found.isPresent());
        assertEquals(savedFinanceInfo.getId(), found.get().getId());
        assertEquals(clientId, found.get().getClientId());
    }

    @Test
    @DisplayName("Deve persistir valores decimais com precisão correta")
    void shouldPersistDecimalValuesWithCorrectPrecision() {
        financeInfo.setIncome(new BigDecimal("5432.10"));
        financeInfo.setNetWorth(new BigDecimal("123456.78"));

        FinanceInfo savedFinanceInfo = financeInfoRepository.save(financeInfo);
        entityManager.flush();
        entityManager.clear();

        Optional<FinanceInfo> found = financeInfoRepository.findById(savedFinanceInfo.getId());

        assertTrue(found.isPresent());
        assertEquals(0, new BigDecimal("5432.10").compareTo(found.get().getIncome()));
        assertEquals(0, new BigDecimal("123456.78").compareTo(found.get().getNetWorth()));
    }

    @Test
    @DisplayName("Deve manter relacionamento correto com clientId")
    void shouldMaintainCorrectRelationshipWithClientId() {
        FinanceInfo savedFinanceInfo = entityManager.persist(financeInfo);
        entityManager.flush();
        entityManager.clear();

        Optional<FinanceInfo> found = financeInfoRepository.findByClientId(clientId);

        assertTrue(found.isPresent());
        assertEquals(savedFinanceInfo.getId(), found.get().getId());
        assertEquals(clientId, found.get().getClientId());
    }

    @Test
    @DisplayName("Deve permitir salvar múltiplas informações financeiras para diferentes clientes")
    void shouldAllowSavingMultipleFinanceInfosForDifferentClients() {
        UUID clientId2 = UUID.randomUUID();

        FinanceInfo financeInfo2 = new FinanceInfo();
        financeInfo2.setClientId(clientId2);
        financeInfo2.setIncome(new BigDecimal("7000.00"));
        financeInfo2.setProfission("Médico");
        financeInfo2.setNetWorth(new BigDecimal("100000.00"));

        entityManager.persist(financeInfo);
        entityManager.persist(financeInfo2);
        entityManager.flush();

        Optional<FinanceInfo> found1 = financeInfoRepository.findByClientId(clientId);
        Optional<FinanceInfo> found2 = financeInfoRepository.findByClientId(clientId2);

        assertTrue(found1.isPresent());
        assertTrue(found2.isPresent());
        assertNotEquals(found1.get().getId(), found2.get().getId());
        assertEquals("Desenvolvedor", found1.get().getProfission());
        assertEquals("Médico", found2.get().getProfission());
    }

    @Test
    @DisplayName("Deve persistir profissão com caracteres especiais")
    void shouldPersistProfissionWithSpecialCharacters() {
        financeInfo.setProfission("Técnico em Informática");

        FinanceInfo savedFinanceInfo = financeInfoRepository.save(financeInfo);
        entityManager.flush();
        entityManager.clear();

        Optional<FinanceInfo> found = financeInfoRepository.findById(savedFinanceInfo.getId());

        assertTrue(found.isPresent());
        assertEquals("Técnico em Informática", found.get().getProfission());
    }

    @Test
    @DisplayName("Deve gerar ID automaticamente ao salvar")
    void shouldGenerateIdAutomaticallyWhenSaving() {
        assertNull(financeInfo.getId());

        FinanceInfo savedFinanceInfo = financeInfoRepository.save(financeInfo);

        assertNotNull(savedFinanceInfo.getId());
    }

    @Test
    @DisplayName("Deve contar todas as informações financeiras")
    void shouldCountAllFinanceInfos() {
        entityManager.persist(financeInfo);

        FinanceInfo financeInfo2 = new FinanceInfo();
        financeInfo2.setClientId(UUID.randomUUID());
        financeInfo2.setIncome(new BigDecimal("8000.00"));
        financeInfo2.setProfission("Professor");
        financeInfo2.setNetWorth(new BigDecimal("40000.00"));
        entityManager.persist(financeInfo2);

        entityManager.flush();

        long count = financeInfoRepository.count();

        assertEquals(2, count);
    }
}
