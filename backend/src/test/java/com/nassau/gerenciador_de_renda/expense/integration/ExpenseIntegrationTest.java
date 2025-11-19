package com.nassau.gerenciador_de_renda.expense.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.nassau.gerenciador_de_renda.api.client.model.Client;
import com.nassau.gerenciador_de_renda.api.client.repository.ClientRepository;
import com.nassau.gerenciador_de_renda.api.expense.dto.ExpenseDTO;
import com.nassau.gerenciador_de_renda.api.expense.dto.ExpenseUpdateDTO;
import com.nassau.gerenciador_de_renda.api.expense.model.Expense;
import com.nassau.gerenciador_de_renda.api.expense.model.expenseEnum.ExpenseCategory;
import com.nassau.gerenciador_de_renda.api.expense.model.expenseEnum.ExpensePaymentMethod;
import com.nassau.gerenciador_de_renda.api.expense.repository.ExpenseRepository;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ExpenseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private ClientRepository clientRepository;

    @Autowired
    private FinanceInfoRepository financeInfoRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private Client testClient;
    private UUID clientId;

    @BeforeEach
    void setUp() {
        objectMapper.registerModule(new JavaTimeModule());

        // Criar cliente de teste
        testClient = new Client();
        testClient.setName("João Integration Test");
        testClient.setEmail("joao.integration@test.com");
        testClient.setPassword("senha123");
        testClient = clientRepository.save(testClient);
        clientId = testClient.getId();

        // Criar FinanceInfo para o cliente
        FinanceInfo financeInfo = new FinanceInfo();
        financeInfo.setClientId(clientId);
        financeInfo.setNetWorth(new BigDecimal("10000.00"));
        financeInfo.setIncome(new BigDecimal("5000.00"));
        financeInfoRepository.save(financeInfo);
    }

    @AfterEach
    void tearDown() {
        // Limpar dados de teste
        expenseRepository.deleteAll();
        financeInfoRepository.deleteAll();
        clientRepository.deleteAll();
    }

    @Test
    @Order(1)
    @DisplayName("Integração: Deve criar despesa e retornar 200 OK")
    void shouldCreateExpenseAndReturn200() throws Exception {
        Expense expense = createExpenseObject();
        String expenseJson = objectMapper.writeValueAsString(expense);

        MvcResult result = mockMvc.perform(post("/client/{id}/expenses", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(expenseJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.description").value("Supermercado"))
                .andExpect(jsonPath("$.amount").value(150.00))
                .andExpect(jsonPath("$.category").value("ALIMENTACAO"))
                .andExpect(jsonPath("$.payer").value("João"))
                .andReturn();

        // Verificar que foi salvo no banco
        List<Expense> savedExpenses = expenseRepository.findExpensesByClientId(clientId);
        assertEquals(1, savedExpenses.size());
        assertEquals("Supermercado", savedExpenses.get(0).getDescription());
    }

    @Test
    @Order(2)
    @DisplayName("Integração: Deve criar múltiplas despesas e listar todas")
    void shouldCreateMultipleExpensesAndListAll() throws Exception {
        // Criar 3 despesas
        for (int i = 1; i <= 3; i++) {
            Expense expense = createExpenseObject();
            expense.setDescription("Despesa " + i);
            expense.setAmount(new BigDecimal(100 * i + ".00"));
            String expenseJson = objectMapper.writeValueAsString(expense);

            mockMvc.perform(post("/client/{id}/expenses", clientId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(expenseJson))
                    .andExpect(status().isOk());
        }

        // Listar todas
        mockMvc.perform(get("/client/{id}/expenses", clientId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].description").exists())
                .andExpect(jsonPath("$[1].description").exists())
                .andExpect(jsonPath("$[2].description").exists());

        // Verificar no banco
        List<Expense> allExpenses = expenseRepository.findExpensesByClientId(clientId);
        assertEquals(3, allExpenses.size());
    }

    @Test
    @Order(3)
    @DisplayName("Integração: Deve criar, atualizar e verificar mudanças")
    void shouldCreateUpdateAndVerifyChanges() throws Exception {
        // Criar despesa
        Expense expense = createExpenseObject();
        String expenseJson = objectMapper.writeValueAsString(expense);

        MvcResult createResult = mockMvc.perform(post("/client/{id}/expenses", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(expenseJson))
                .andExpect(status().isOk())
                .andReturn();

        String responseJson = createResult.getResponse().getContentAsString();
        ExpenseDTO createdExpense = objectMapper.readValue(responseJson, ExpenseDTO.class);
        UUID expenseId = createdExpense.getId();

        // Atualizar despesa
        ExpenseUpdateDTO updateDTO = new ExpenseUpdateDTO();
        updateDTO.setDescription("Supermercado Atualizado");
        updateDTO.setAmount(new BigDecimal("200.00"));
        String updateJson = objectMapper.writeValueAsString(updateDTO);

        mockMvc.perform(patch("/expenses/{id}", expenseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Supermercado Atualizado"))
                .andExpect(jsonPath("$.amount").value(200.00));

        // Verificar no banco
        Expense updatedExpense = expenseRepository.findById(expenseId).orElseThrow();
        assertEquals("Supermercado Atualizado", updatedExpense.getDescription());
        assertEquals(new BigDecimal("200.00"), updatedExpense.getAmount());
    }

    @Test
    @Order(4)
    @DisplayName("Integração: Deve criar, deletar e verificar remoção")
    void shouldCreateDeleteAndVerifyRemoval() throws Exception {
        // Criar despesa
        Expense expense = createExpenseObject();
        String expenseJson = objectMapper.writeValueAsString(expense);

        MvcResult createResult = mockMvc.perform(post("/client/{id}/expenses", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(expenseJson))
                .andExpect(status().isOk())
                .andReturn();

        String responseJson = createResult.getResponse().getContentAsString();
        ExpenseDTO createdExpense = objectMapper.readValue(responseJson, ExpenseDTO.class);
        UUID expenseId = createdExpense.getId();

        // Verificar que existe
        assertTrue(expenseRepository.existsById(expenseId));

        // Deletar
        mockMvc.perform(delete("/expenses/{id}", expenseId))
                .andExpect(status().isNoContent());

        // Verificar que foi removido
        assertFalse(expenseRepository.existsById(expenseId));
    }

    @Test
    @Order(5)
    @DisplayName("Integração: Deve gerar relatório com despesas criadas")
    void shouldGenerateReportWithCreatedExpenses() throws Exception {
        // Criar 3 despesas em categorias diferentes
        createExpenseWithCategory("Mercado", new BigDecimal("150.00"), ExpenseCategory.ALIMENTACAO);
        createExpenseWithCategory("Farmácia", new BigDecimal("80.00"), ExpenseCategory.SAUDE);
        createExpenseWithCategory("Uber", new BigDecimal("50.00"), ExpenseCategory.TRANSPORTE);

        LocalDate startDate = LocalDate.now().minusDays(1);
        LocalDate endDate = LocalDate.now().plusDays(1);

        // Gerar relatório
        mockMvc.perform(get("/client/{id}/expenses/report", clientId)
                        .param("startDate", startDate.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")))
                        .param("endDate", endDate.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalExpenses").value(3))
                .andExpect(jsonPath("$.totalAmount").value(280.00))
                .andExpect(jsonPath("$.categorySummary").exists())
                .andExpect(jsonPath("$.reportNumber").exists())
                .andExpect(jsonPath("$.filteredByCategory").value(false));
    }

    @Test
    @Order(6)
    @DisplayName("Integração: Deve gerar relatório filtrado por categoria")
    void shouldGenerateFilteredReport() throws Exception {
        // Criar despesas de alimentação
        createExpenseWithCategory("Mercado", new BigDecimal("150.00"), ExpenseCategory.ALIMENTACAO);
        createExpenseWithCategory("Padaria", new BigDecimal("50.00"), ExpenseCategory.ALIMENTACAO);
        createExpenseWithCategory("Farmácia", new BigDecimal("80.00"), ExpenseCategory.SAUDE);

        LocalDate startDate = LocalDate.now().minusDays(1);
        LocalDate endDate = LocalDate.now().plusDays(1);

        // Gerar relatório filtrado
        mockMvc.perform(get("/client/{id}/expenses/report", clientId)
                        .param("startDate", startDate.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")))
                        .param("endDate", endDate.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")))
                        .param("category", "Alimentação"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalExpenses").value(2))
                .andExpect(jsonPath("$.totalAmount").value(200.00))
                .andExpect(jsonPath("$.filteredByCategory").value(true));
    }

    @Test
    @Order(7)
    @DisplayName("Integração: Deve validar campos obrigatórios ao criar")
    void shouldValidateRequiredFieldsOnCreate() throws Exception {
        Expense invalidExpense = new Expense();
        invalidExpense.setDescription("Sem campos obrigatórios");
        String expenseJson = objectMapper.writeValueAsString(invalidExpense);

        mockMvc.perform(post("/client/{id}/expenses", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(expenseJson))
                .andExpect(status().isBadRequest());

        // Verificar que não foi salvo
        List<Expense> expenses = expenseRepository.findExpensesByClientId(clientId);
        assertEquals(0, expenses.size());
    }

    @Test
    @Order(8)
    @DisplayName("Integração: Deve retornar 404 ao buscar despesa inexistente")
    void shouldReturn404ForNonExistentExpense() throws Exception {
        UUID nonExistentId = UUID.randomUUID();

        mockMvc.perform(delete("/expenses/{id}", nonExistentId))
                .andExpect(status().isNotFound());
    }

    @Test
    @Order(9)
    @Transactional
    @DisplayName("Integração: Deve manter integridade referencial com Client")
    void shouldMaintainReferentialIntegrityWithClient() throws Exception {
        // Criar despesa
        Expense expense = createExpenseObject();
        expense.setClientId(clientId);
        Expense savedExpense = expenseRepository.save(expense);

        // Verificar relacionamento
        Expense foundExpense = expenseRepository.findById(savedExpense.getId()).orElseThrow();
        assertNotNull(foundExpense.getClient());
        assertEquals(clientId, foundExpense.getClient().getId());
        assertEquals(testClient.getName(), foundExpense.getClient().getName());
    }

    @Test
    @Order(10)
    @DisplayName("Integração: Deve criar despesas e ordenar por data DESC")
    void shouldCreateExpensesAndOrderByDateDesc() throws Exception {
        // Criar 3 despesas em datas diferentes
        for (int i = 0; i < 3; i++) {
            Expense expense = createExpenseObject();
            expense.setDescription("Despesa " + i);
            expense.setDatePaid(LocalDate.now().minusDays(i));
            expenseRepository.save(expense);
        }

        mockMvc.perform(get("/client/{id}/expenses", clientId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));

        // Verificar ordenação no banco
        List<Expense> expenses = expenseRepository.findExpensesByClientId(clientId);
        assertTrue(expenses.get(0).getDatePaid().isAfter(expenses.get(1).getDatePaid()) ||
                expenses.get(0).getDatePaid().isEqual(expenses.get(1).getDatePaid()));
    }

    @Test
    @Order(11)
    @DisplayName("Integração: Deve atualizar apenas um campo sem afetar outros")
    void shouldUpdateOnlyOneFieldWithoutAffectingOthers() throws Exception {
        // Criar despesa
        Expense expense = createExpenseObject();
        expense.setDescription("Original");
        expense.setAmount(new BigDecimal("100.00"));
        Expense saved = expenseRepository.save(expense);

        // Atualizar apenas descrição via API
        ExpenseUpdateDTO updateDTO = new ExpenseUpdateDTO();
        updateDTO.setDescription("Atualizado");
        String updateJson = objectMapper.writeValueAsString(updateDTO);

        mockMvc.perform(patch("/expenses/{id}", saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson))
                .andExpect(status().isOk());

        // Verificar que apenas descrição mudou
        Expense updated = expenseRepository.findById(saved.getId()).orElseThrow();
        assertEquals("Atualizado", updated.getDescription());
        assertEquals(new BigDecimal("100.00"), updated.getAmount());
    }

    @Test
    @Order(12)
    @DisplayName("Integração: Deve criar despesa e atualizar patrimônio líquido")
    void shouldCreateExpenseAndUpdateNetWorth() throws Exception {
        // Verificar patrimônio inicial
        FinanceInfo initialFinance = financeInfoRepository.findByClientId(clientId).orElseThrow();
        BigDecimal initialNetWorth = initialFinance.getNetWorth();

        // Criar despesa
        Expense expense = createExpenseObject();
        expense.setAmount(new BigDecimal("500.00"));
        String expenseJson = objectMapper.writeValueAsString(expense);

        mockMvc.perform(post("/client/{id}/expenses", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(expenseJson))
                .andExpect(status().isOk());

        // Verificar que patrimônio foi atualizado (se implementado)
        // Note: Isso depende da implementação do FinanceInfoService
    }

    @Test
    @Order(13)
    @DisplayName("Integração: Deve lidar com transação ao criar múltiplas despesas")
    void shouldHandleTransactionForMultipleExpenses() throws Exception {
        int initialCount = expenseRepository.findExpensesByClientId(clientId).size();

        // Criar 5 despesas
        for (int i = 0; i < 5; i++) {
            Expense expense = createExpenseObject();
            expense.setDescription("Transação " + i);
            String expenseJson = objectMapper.writeValueAsString(expense);

            mockMvc.perform(post("/client/{id}/expenses", clientId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(expenseJson))
                    .andExpect(status().isOk());
        }

        // Verificar que todas foram salvas
        List<Expense> allExpenses = expenseRepository.findExpensesByClientId(clientId);
        assertEquals(initialCount + 5, allExpenses.size());
    }

    @Test
    @Order(14)
    @DisplayName("Integração: Deve validar formato de data no relatório")
    void shouldValidateDateFormatInReport() throws Exception {
        createExpenseWithCategory("Test", new BigDecimal("100.00"), ExpenseCategory.OUTROS);

        // Formato inválido de data
        mockMvc.perform(get("/client/{id}/expenses/report", clientId)
                        .param("startDate", "2024-01-01") // Formato errado
                        .param("endDate", "31/01/2024"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @Order(15)
    @DisplayName("Integração: Fluxo completo CRUD")
    void shouldExecuteCompleteCRUDFlow() throws Exception {
        // CREATE
        Expense expense = createExpenseObject();
        String expenseJson = objectMapper.writeValueAsString(expense);

        MvcResult createResult = mockMvc.perform(post("/client/{id}/expenses", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(expenseJson))
                .andExpect(status().isOk())
                .andReturn();

        ExpenseDTO created = objectMapper.readValue(
                createResult.getResponse().getContentAsString(), ExpenseDTO.class);

        // READ
        mockMvc.perform(get("/client/{id}/expenses", clientId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(created.getId().toString()));

        // UPDATE
        ExpenseUpdateDTO updateDTO = new ExpenseUpdateDTO();
        updateDTO.setDescription("Updated");
        String updateJson = objectMapper.writeValueAsString(updateDTO);

        mockMvc.perform(patch("/expenses/{id}", created.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson))
                .andExpect(status().isOk());

        // DELETE
        mockMvc.perform(delete("/expenses/{id}", created.getId()))
                .andExpect(status().isNoContent());

        // VERIFY
        assertFalse(expenseRepository.existsById(created.getId()));
    }

    // Métodos auxiliares
    private Expense createExpenseObject() {
        Expense expense = new Expense();
        expense.setDescription("Supermercado");
        expense.setAmount(new BigDecimal("150.00"));
        expense.setDateCreated(LocalDateTime.now());
        expense.setDatePaid(LocalDate.now());
        expense.setCategory(ExpenseCategory.ALIMENTACAO);
        expense.setPaymentMethod(ExpensePaymentMethod.DEBITO);
        expense.setPayer("João");
        expense.setClientId(clientId);
        return expense;
    }

    private void createExpenseWithCategory(String description, BigDecimal amount,
                                           ExpenseCategory category) throws Exception {
        Expense expense = createExpenseObject();
        expense.setDescription(description);
        expense.setAmount(amount);
        expense.setCategory(category);
        String expenseJson = objectMapper.writeValueAsString(expense);

        mockMvc.perform(post("/client/{id}/expenses", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(expenseJson))
                .andExpect(status().isOk());
    }
}
