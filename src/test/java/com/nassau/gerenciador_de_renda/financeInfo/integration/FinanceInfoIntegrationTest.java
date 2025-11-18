package com.nassau.gerenciador_de_renda.financeInfo.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nassau.gerenciador_de_renda.api.financeInfo.dto.FinanceInfoDTO;
import com.nassau.gerenciador_de_renda.api.financeInfo.dto.FinanceInfoUpdateDTO;
import com.nassau.gerenciador_de_renda.api.financeInfo.model.FinanceInfo;
import com.nassau.gerenciador_de_renda.api.financeInfo.repository.FinanceInfoRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("FinanceInfo Integration Tests")
class FinanceInfoIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private FinanceInfoRepository financeInfoRepository;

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

    @AfterEach
    void tearDown() {
        financeInfoRepository.deleteAll();
    }

    @Test
    @Order(1)
    @DisplayName("Integração: Ciclo completo de CRUD")
    @Transactional
    void shouldPerformCompleteCRUDCycle() throws Exception {
        // CREATE
        MvcResult createResult = mockMvc.perform(post("/clients/{clientId}/finance-infos", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(financeInfo)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.income").value(5000.00))
                .andExpect(jsonPath("$.profission").value("Desenvolvedor"))
                .andExpect(jsonPath("$.netWorth").value(50000.00))
                .andReturn();

        String createResponse = createResult.getResponse().getContentAsString();
        FinanceInfoDTO createdDTO = objectMapper.readValue(createResponse, FinanceInfoDTO.class);
        UUID financeInfoId = createdDTO.getId();

        // READ
        mockMvc.perform(get("/clients/{clientId}/finance-infos", clientId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(financeInfoId.toString()))
                .andExpect(jsonPath("$.income").value(5000.00))
                .andExpect(jsonPath("$.profission").value("Desenvolvedor"));

        // UPDATE
        FinanceInfoUpdateDTO updateDTO = new FinanceInfoUpdateDTO();
        updateDTO.setIncome(new BigDecimal("6000.00"));
        updateDTO.setProfission("Engenheiro Senior");

        mockMvc.perform(patch("/clients/{clientId}/finance-infos/{id}", clientId, financeInfoId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.income").value(6000.00))
                .andExpect(jsonPath("$.profission").value("Engenheiro Senior"));

        // READ após UPDATE
        mockMvc.perform(get("/clients/{clientId}/finance-infos", clientId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.income").value(6000.00))
                .andExpect(jsonPath("$.profission").value("Engenheiro Senior"));

        // DELETE
        mockMvc.perform(delete("/clients/{clientId}/finance-infos/{id}", clientId, financeInfoId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        // Verificar que foi deletado
        assertEquals(0, financeInfoRepository.count());
    }

    @Test
    @Order(2)
    @DisplayName("Integração: Validação de campos obrigatórios ao criar")
    void shouldValidateRequiredFieldsWhenCreating() throws Exception {
        FinanceInfo invalidFinanceInfo = new FinanceInfo();
        invalidFinanceInfo.setClientId(clientId);
        // Sem income e netWorth (obrigatórios)

        mockMvc.perform(post("/clients/{clientId}/finance-infos", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidFinanceInfo)))
                .andExpect(status().isBadRequest());

        assertEquals(0, financeInfoRepository.count());
    }

    @Test
    @Order(3)
    @DisplayName("Integração: Validação de valores mínimos")
    void shouldValidateMinimumValues() throws Exception {
        financeInfo.setIncome(new BigDecimal("0.00"));
        financeInfo.setNetWorth(new BigDecimal("-100.00"));

        mockMvc.perform(post("/clients/{clientId}/finance-infos", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(financeInfo)))
                .andExpect(status().isBadRequest());

        assertEquals(0, financeInfoRepository.count());
    }

    @Test
    @Order(4)
    @DisplayName("Integração: Validação de formato de profissão")
    void shouldValidateProfissionFormat() throws Exception {
        financeInfo.setProfission("Dev123");

        mockMvc.perform(post("/clients/{clientId}/finance-infos", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(financeInfo)))
                .andExpect(status().isBadRequest());

        assertEquals(0, financeInfoRepository.count());
    }

    @Test
    @Order(5)
    @DisplayName("Integração: Validação de tamanho mínimo de profissão")
    void shouldValidateProfissionMinLength() throws Exception {
        financeInfo.setProfission("AB");

        mockMvc.perform(post("/clients/{clientId}/finance-infos", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(financeInfo)))
                .andExpect(status().isBadRequest());

        assertEquals(0, financeInfoRepository.count());
    }

    @Test
    @Order(6)
    @DisplayName("Integração: Atualização parcial de campos")
    @Transactional
    void shouldPartiallyUpdateFields() throws Exception {
        // Criar registro
        FinanceInfo saved = financeInfoRepository.save(financeInfo);

        // Atualizar apenas a renda
        FinanceInfoUpdateDTO updateDTO = new FinanceInfoUpdateDTO();
        updateDTO.setIncome(new BigDecimal("7000.00"));

        mockMvc.perform(patch("/clients/{clientId}/finance-infos/{id}", clientId, saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.income").value(7000.00))
                .andExpect(jsonPath("$.profission").value("Desenvolvedor"))
                .andExpect(jsonPath("$.netWorth").value(50000.00));
    }

    @Test
    @Order(7)
    @DisplayName("Integração: Não deve atualizar com valores iguais aos anteriores")
    @Transactional
    void shouldNotUpdateWithSameValues() throws Exception {
        FinanceInfo saved = financeInfoRepository.save(financeInfo);

        FinanceInfoUpdateDTO updateDTO = new FinanceInfoUpdateDTO();
        updateDTO.setIncome(new BigDecimal("5000.00")); // Mesmo valor

        mockMvc.perform(patch("/clients/{clientId}/finance-infos/{id}", clientId, saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDTO)))
                .andExpect(status().isConflict());
    }

    @Test
    @Order(8)
    @DisplayName("Integração: Buscar informações de cliente inexistente")
    void shouldReturnErrorWhenSearchingNonExistentClient() throws Exception {
        UUID nonExistentClientId = UUID.randomUUID();

        mockMvc.perform(get("/clients/{clientId}/finance-infos", nonExistentClientId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isInternalServerError());
    }

    @Test
    @Order(9)
    @DisplayName("Integração: Deletar informações inexistentes")
    void shouldReturnErrorWhenDeletingNonExistentFinanceInfo() throws Exception {
        UUID nonExistentId = UUID.randomUUID();

        mockMvc.perform(delete("/clients/{clientId}/finance-infos/{id}", clientId, nonExistentId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isInternalServerError());
    }

    @Test
    @Order(10)
    @DisplayName("Integração: Persistência de valores decimais com precisão")
    @Transactional
    void shouldPersistDecimalValuesWithPrecision() throws Exception {
        financeInfo.setIncome(new BigDecimal("5432.10"));
        financeInfo.setNetWorth(new BigDecimal("123456.78"));

        MvcResult result = mockMvc.perform(post("/clients/{clientId}/finance-infos", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(financeInfo)))
                .andExpect(status().isOk())
                .andReturn();

        String response = result.getResponse().getContentAsString();
        FinanceInfoDTO dto = objectMapper.readValue(response, FinanceInfoDTO.class);

        // Verificar na resposta
        assertEquals(0, new BigDecimal("5432.10").compareTo(dto.getIncome()));
        assertEquals(0, new BigDecimal("123456.78").compareTo(dto.getNetWorth()));

        // Verificar no banco
        FinanceInfo fromDb = financeInfoRepository.findById(dto.getId()).orElseThrow();
        assertEquals(0, new BigDecimal("5432.10").compareTo(fromDb.getIncome()));
        assertEquals(0, new BigDecimal("123456.78").compareTo(fromDb.getNetWorth()));
    }

    @Test
    @Order(11)
    @DisplayName("Integração: Múltiplas informações financeiras para diferentes clientes")
    @Transactional
    void shouldHandleMultipleFinanceInfosForDifferentClients() throws Exception {
        UUID clientId1 = UUID.randomUUID();
        UUID clientId2 = UUID.randomUUID();

        FinanceInfo info1 = new FinanceInfo();
        info1.setClientId(clientId1);
        info1.setIncome(new BigDecimal("5000.00"));
        info1.setProfission("Desenvolvedor");
        info1.setNetWorth(new BigDecimal("50000.00"));

        FinanceInfo info2 = new FinanceInfo();
        info2.setClientId(clientId2);
        info2.setIncome(new BigDecimal("8000.00"));
        info2.setProfission("Médico");
        info2.setNetWorth(new BigDecimal("100000.00"));

        // Criar primeira informação
        mockMvc.perform(post("/clients/{clientId}/finance-infos", clientId1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(info1)))
                .andExpect(status().isOk());

        // Criar segunda informação
        mockMvc.perform(post("/clients/{clientId}/finance-infos", clientId2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(info2)))
                .andExpect(status().isOk());

        // Verificar primeira
        mockMvc.perform(get("/clients/{clientId}/finance-infos", clientId1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profission").value("Desenvolvedor"))
                .andExpect(jsonPath("$.income").value(5000.00));

        // Verificar segunda
        mockMvc.perform(get("/clients/{clientId}/finance-infos", clientId2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profission").value("Médico"))
                .andExpect(jsonPath("$.income").value(8000.00));

        assertEquals(2, financeInfoRepository.count());
    }

    @Test
    @Order(12)
    @DisplayName("Integração: Validação de dígitos inteiros e decimais")
    void shouldValidateIntegerAndDecimalDigits() throws Exception {
        // Valor com mais de 15 dígitos inteiros
        financeInfo.setIncome(new BigDecimal("1234567890123456.00"));

        mockMvc.perform(post("/clients/{clientId}/finance-infos", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(financeInfo)))
                .andExpect(status().isBadRequest());

        assertEquals(0, financeInfoRepository.count());
    }

    @Test
    @Order(13)
    @DisplayName("Integração: Transação completa com rollback em caso de erro")
    @Transactional
    void shouldRollbackTransactionOnError() throws Exception {
        long countBefore = financeInfoRepository.count();

        // Tentar criar com dados inválidos
        financeInfo.setIncome(new BigDecimal("-100.00"));

        try {
            mockMvc.perform(post("/clients/{clientId}/finance-infos", clientId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(financeInfo)))
                    .andExpect(status().isBadRequest());
        } catch (Exception e) {
            // Esperado
        }

        // Verificar que nada foi persistido
        assertEquals(countBefore, financeInfoRepository.count());
    }

    @Test
    @Order(14)
    @DisplayName("Integração: Caracteres especiais em profissão")
    @Transactional
    void shouldHandleSpecialCharactersInProfission() throws Exception {
        financeInfo.setProfission("Técnico em Informática");

        MvcResult result = mockMvc.perform(post("/clients/{clientId}/finance-infos", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(financeInfo)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profission").value("Técnico em Informática"))
                .andReturn();

        String response = result.getResponse().getContentAsString();
        FinanceInfoDTO dto = objectMapper.readValue(response, FinanceInfoDTO.class);

        // Verificar no banco
        FinanceInfo fromDb = financeInfoRepository.findById(dto.getId()).orElseThrow();
        assertEquals("Técnico em Informática", fromDb.getProfission());
    }

    @Test
    @Order(15)
    @DisplayName("Integração: Atualização de múltiplos campos simultaneamente")
    @Transactional
    void shouldUpdateMultipleFieldsSimultaneously() throws Exception {
        FinanceInfo saved = financeInfoRepository.save(financeInfo);

        FinanceInfoUpdateDTO updateDTO = new FinanceInfoUpdateDTO();
        updateDTO.setIncome(new BigDecimal("10000.00"));
        updateDTO.setProfission("Arquiteto de Software");
        updateDTO.setNetWorth(new BigDecimal("150000.00"));

        mockMvc.perform(patch("/clients/{clientId}/finance-infos/{id}", clientId, saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.income").value(10000.00))
                .andExpect(jsonPath("$.profission").value("Arquiteto de Software"))
                .andExpect(jsonPath("$.netWorth").value(150000.00));

        // Verificar no banco
        FinanceInfo fromDb = financeInfoRepository.findByClientId(clientId).orElseThrow();
        assertEquals(0, new BigDecimal("10000.00").compareTo(fromDb.getIncome()));
        assertEquals("Arquiteto de Software", fromDb.getProfission());
        assertEquals(0, new BigDecimal("150000.00").compareTo(fromDb.getNetWorth()));
    }
}
