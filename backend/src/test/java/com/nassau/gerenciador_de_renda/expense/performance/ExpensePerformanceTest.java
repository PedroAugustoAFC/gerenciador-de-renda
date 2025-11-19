package com.nassau.gerenciador_de_renda.expense.performance;

import com.nassau.gerenciador_de_renda.api.client.model.Client;
import com.nassau.gerenciador_de_renda.api.client.repository.ClientRepository;
import com.nassau.gerenciador_de_renda.api.expense.dto.ExpenseDTO;
import com.nassau.gerenciador_de_renda.api.expense.dto.ExpenseReportDTO;
import com.nassau.gerenciador_de_renda.api.expense.model.Expense;
import com.nassau.gerenciador_de_renda.api.expense.model.expenseEnum.ExpenseCategory;
import com.nassau.gerenciador_de_renda.api.expense.model.expenseEnum.ExpensePaymentMethod;
import com.nassau.gerenciador_de_renda.api.expense.repository.ExpenseRepository;
import com.nassau.gerenciador_de_renda.api.expense.service.ExpenseService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.util.StopWatch;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ExpensePerformanceTest {

    @Autowired
    private ExpenseService expenseService;

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private ClientRepository clientRepository;

    private Client testClient;
    private Random random = new Random();

    @BeforeAll
    void setupAll() {
        // Criar cliente para testes
        testClient = new Client();
        testClient.setName("Performance Test Client");
        testClient.setEmail("performance@test.com");
        testClient.setPassword("senha123");
        testClient = clientRepository.save(testClient);
    }

    @AfterAll
    void tearDownAll() {
        expenseRepository.deleteAll();
        clientRepository.deleteAll();
    }

    @BeforeEach
    void setUp() {
        expenseRepository.deleteAll();
    }

    @Test
    @Order(1)
    @DisplayName("Performance: Criar 100 despesas em menos de 5 segundos")
    void shouldCreate100ExpensesInLessThan5Seconds() {
        StopWatch stopWatch = new StopWatch();
        stopWatch.start();

        for (int i = 0; i < 100; i++) {
            Expense expense = createRandomExpense();
            expenseService.createExpense(expense);
        }

        stopWatch.stop();
        long timeInSeconds = stopWatch.getTotalTimeMillis() / 1000;

        System.out.println("⏱️ Tempo para criar 100 despesas: " + stopWatch.getTotalTimeMillis() + "ms");
        assertTrue(timeInSeconds < 5, "Criação de 100 despesas levou mais de 5 segundos: " + timeInSeconds + "s");
    }

    @Test
    @Order(2)
    @DisplayName("Performance: Buscar todas as despesas com 1000 registros em menos de 2 segundos")
    void shouldFetchAllExpensesWith1000RecordsInLessThan2Seconds() {
        // Criar 1000 despesas em batch
        List<Expense> expenses = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            expenses.add(createRandomExpense());
        }
        expenseRepository.saveAll(expenses);

        StopWatch stopWatch = new StopWatch();
        stopWatch.start();

        List<ExpenseDTO> result = expenseService.getAllExpensesByClient(testClient.getId());

        stopWatch.stop();
        long timeInMillis = stopWatch.getTotalTimeMillis();

        System.out.println("⏱️ Tempo para buscar 1000 despesas: " + timeInMillis + "ms");
        assertEquals(1000, result.size());
        assertTrue(timeInMillis < 2000, "Busca de 1000 despesas levou mais de 2 segundos: " + timeInMillis + "ms");
    }

    @Test
    @Order(3)
    @DisplayName("Performance: Gerar relatório com 500 despesas em menos de 3 segundos")
    void shouldGenerateReportWith500ExpensesInLessThan3Seconds() {
        // Criar 500 despesas
        List<Expense> expenses = new ArrayList<>();
        LocalDate startDate = LocalDate.now().minusMonths(6);

        for (int i = 0; i < 500; i++) {
            Expense expense = createRandomExpense();
            expense.setDatePaid(startDate.plusDays(i % 180));
            expenses.add(expense);
        }
        expenseRepository.saveAll(expenses);

        StopWatch stopWatch = new StopWatch();
        stopWatch.start();

        ExpenseReportDTO report = expenseService.generateExpenseReport(
                testClient.getId(),
                startDate,
                LocalDate.now(),
                null
        );

        stopWatch.stop();
        long timeInMillis = stopWatch.getTotalTimeMillis();

        System.out.println("⏱️ Tempo para gerar relatório com 500 despesas: " + timeInMillis + "ms");
        assertNotNull(report);
        assertEquals(500, report.getTotalExpenses());
        assertTrue(timeInMillis < 3000, "Geração de relatório levou mais de 3 segundos: " + timeInMillis + "ms");
    }

    @Test
    @Order(4)
    @DisplayName("Performance: Atualizar 50 despesas em menos de 2 segundos")
    void shouldUpdate50ExpensesInLessThan2Seconds() {
        // Criar 50 despesas
        List<Expense> expenses = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            expenses.add(createRandomExpense());
        }
        List<Expense> savedExpenses = expenseRepository.saveAll(expenses);

        StopWatch stopWatch = new StopWatch();
        stopWatch.start();

        for (Expense expense : savedExpenses) {
            expense.setDescription("Updated " + random.nextInt(1000));
            expenseRepository.save(expense);
        }

        stopWatch.stop();
        long timeInMillis = stopWatch.getTotalTimeMillis();

        System.out.println("⏱️ Tempo para atualizar 50 despesas: " + timeInMillis + "ms");
        assertTrue(timeInMillis < 2000, "Atualização de 50 despesas levou mais de 2 segundos: " + timeInMillis + "ms");
    }

    @Test
    @Order(5)
    @DisplayName("Performance: Deletar 100 despesas em menos de 2 segundos")
    void shouldDelete100ExpensesInLessThan2Seconds() {
        // Criar 100 despesas
        List<Expense> expenses = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            Expense expense = createRandomExpense();
            expense.setDatePaid(LocalDate.now().minusDays(10)); // Passado para não atualizar FinanceInfo
            expenses.add(expense);
        }
        List<Expense> savedExpenses = expenseRepository.saveAll(expenses);

        StopWatch stopWatch = new StopWatch();
        stopWatch.start();

        for (Expense expense : savedExpenses) {
            expenseService.deleteExpense(expense.getId());
        }

        stopWatch.stop();
        long timeInMillis = stopWatch.getTotalTimeMillis();

        System.out.println("⏱️ Tempo para deletar 100 despesas: " + timeInMillis + "ms");
        assertTrue(timeInMillis < 2000, "Deleção de 100 despesas levou mais de 2 segundos: " + timeInMillis + "ms");
        assertEquals(0, expenseRepository.count());
    }

    @Test
    @Order(6)
    @DisplayName("Performance: Operações concorrentes - 10 threads criando 10 despesas cada")
    void shouldHandleConcurrentCreations() throws InterruptedException, ExecutionException {
        int numberOfThreads = 10;
        int expensesPerThread = 10;
        ExecutorService executorService = Executors.newFixedThreadPool(numberOfThreads);

        StopWatch stopWatch = new StopWatch();
        stopWatch.start();

        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < numberOfThreads; i++) {
            Future<?> future = executorService.submit(() -> {
                for (int j = 0; j < expensesPerThread; j++) {
                    Expense expense = createRandomExpense();
                    expenseService.createExpense(expense);
                }
            });
            futures.add(future);
        }

        // Aguardar todas as threads terminarem
        for (Future<?> future : futures) {
            future.get();
        }

        stopWatch.stop();
        executorService.shutdown();

        long timeInSeconds = stopWatch.getTotalTimeMillis() / 1000;
        long totalExpenses = expenseRepository.count();

        System.out.println("⏱️ Tempo para 100 criações concorrentes: " + stopWatch.getTotalTimeMillis() + "ms");
        System.out.println("📊 Total de despesas criadas: " + totalExpenses);

        assertEquals(100, totalExpenses);
        assertTrue(timeInSeconds < 10, "Criações concorrentes levaram mais de 10 segundos: " + timeInSeconds + "s");
    }

    @Test
    @Order(7)
    @DisplayName("Performance: Busca com filtro de categoria em 1000 registros")
    void shouldFilterByCategoryIn1000RecordsEfficiently() {
        // Criar 1000 despesas com categorias variadas
        List<Expense> expenses = new ArrayList<>();
        ExpenseCategory[] categories = ExpenseCategory.values();

        for (int i = 0; i < 1000; i++) {
            Expense expense = createRandomExpense();
            expense.setCategory(categories[i % categories.length]);
            expense.setDatePaid(LocalDate.now().minusDays(i % 365));
            expenses.add(expense);
        }
        expenseRepository.saveAll(expenses);

        StopWatch stopWatch = new StopWatch();
        stopWatch.start();

        ExpenseReportDTO report = expenseService.generateExpenseReport(
                testClient.getId(),
                LocalDate.now().minusYears(1),
                LocalDate.now(),
                "Alimentação"
        );

        stopWatch.stop();
        long timeInMillis = stopWatch.getTotalTimeMillis();

        System.out.println("⏱️ Tempo para filtrar categoria em 1000 registros: " + timeInMillis + "ms");
        assertNotNull(report);
        assertTrue(report.getTotalExpenses() > 0);
        assertTrue(timeInMillis < 1000, "Filtro de categoria levou mais de 1 segundo: " + timeInMillis + "ms");
    }

    @Test
    @Order(8)
    @DisplayName("Performance: Query JOIN FETCH com 500 registros deve ser eficiente")
    void shouldPerformJoinFetchEfficientlyWith500Records() {
        // Criar 500 despesas
        List<Expense> expenses = new ArrayList<>();
        LocalDate startDate = LocalDate.now().minusMonths(3);

        for (int i = 0; i < 500; i++) {
            Expense expense = createRandomExpense();
            expense.setDatePaid(startDate.plusDays(i % 90));
            expenses.add(expense);
        }
        expenseRepository.saveAll(expenses);

        StopWatch stopWatch = new StopWatch();
        stopWatch.start();

        // Usar query com JOIN FETCH (do repositório)
        List<Expense> result = expenseRepository.findExpensesForReportWithClient(
                testClient.getId(),
                startDate,
                LocalDate.now(),
                null
        );

        stopWatch.stop();
        long timeInMillis = stopWatch.getTotalTimeMillis();

        System.out.println("⏱️ Tempo para JOIN FETCH com 500 registros: " + timeInMillis + "ms");
        assertEquals(500, result.size());
        assertTrue(timeInMillis < 1000, "JOIN FETCH levou mais de 1 segundo: " + timeInMillis + "ms");

        // Verificar que o cliente foi carregado (evitando N+1)
        assertNotNull(result.get(0).getClient());
    }

    @Test
    @Order(9)
    @DisplayName("Performance: Batch insert de 500 despesas deve ser rápido")
    void shouldPerformBatchInsertEfficiently() {
        List<Expense> expenses = new ArrayList<>();

        for (int i = 0; i < 500; i++) {
            expenses.add(createRandomExpense());
        }

        StopWatch stopWatch = new StopWatch();
        stopWatch.start();

        expenseRepository.saveAll(expenses);

        stopWatch.stop();
        long timeInMillis = stopWatch.getTotalTimeMillis();

        System.out.println("⏱️ Tempo para batch insert de 500 registros: " + timeInMillis + "ms");
        assertEquals(500, expenseRepository.count());
        assertTrue(timeInMillis < 3000, "Batch insert levou mais de 3 segundos: " + timeInMillis + "ms");
    }

    @Test
    @Order(10)
    @DisplayName("Performance: Cálculo de percentuais em relatório com múltiplas categorias")
    void shouldCalculatePercentagesEfficientlyInReport() {
        // Criar 300 despesas distribuídas em todas as categorias
        List<Expense> expenses = new ArrayList<>();
        ExpenseCategory[] categories = ExpenseCategory.values();

        for (int i = 0; i < 300; i++) {
            Expense expense = createRandomExpense();
            expense.setCategory(categories[i % categories.length]);
            expenses.add(expense);
        }
        expenseRepository.saveAll(expenses);

        StopWatch stopWatch = new StopWatch();
        stopWatch.start();

        ExpenseReportDTO report = expenseService.generateExpenseReport(
                testClient.getId(),
                LocalDate.now().minusMonths(1),
                LocalDate.now(),
                null
        );

        stopWatch.stop();
        long timeInMillis = stopWatch.getTotalTimeMillis();

        System.out.println("⏱️ Tempo para calcular percentuais com múltiplas categorias: " + timeInMillis + "ms");
        assertNotNull(report.getCategorySummary());
        assertTrue(report.getCategorySummary().size() > 0);
        assertTrue(timeInMillis < 2000, "Cálculo de percentuais levou mais de 2 segundos: " + timeInMillis + "ms");
    }

    @Test
    @Order(11)
    @DisplayName("Performance: Stress test - 5000 despesas")
    @Tag("stress")
    void stressTestWith5000Expenses() {
        System.out.println("🔥 INICIANDO STRESS TEST COM 5000 DESPESAS");

        // Criar 5000 despesas em batch
        List<Expense> expenses = new ArrayList<>();
        for (int i = 0; i < 5000; i++) {
            expenses.add(createRandomExpense());
        }

        StopWatch createWatch = new StopWatch();
        createWatch.start();
        expenseRepository.saveAll(expenses);
        createWatch.stop();

        System.out.println("⏱️ Criação de 5000 despesas: " + createWatch.getTotalTimeMillis() + "ms");

        // Buscar todas
        StopWatch fetchWatch = new StopWatch();
        fetchWatch.start();
        List<ExpenseDTO> allExpenses = expenseService.getAllExpensesByClient(testClient.getId());
        fetchWatch.stop();

        System.out.println("⏱️ Busca de 5000 despesas: " + fetchWatch.getTotalTimeMillis() + "ms");

        // Gerar relatório
        StopWatch reportWatch = new StopWatch();
        reportWatch.start();
        ExpenseReportDTO report = expenseService.generateExpenseReport(
                testClient.getId(),
                LocalDate.now().minusYears(1),
                LocalDate.now(),
                null
        );
        reportWatch.stop();

        System.out.println("⏱️ Relatório com 5000 despesas: " + reportWatch.getTotalTimeMillis() + "ms");

        assertEquals(5000, allExpenses.size());
        assertEquals(5000, report.getTotalExpenses());

        // Tempos aceitáveis para 5000 registros
        assertTrue(createWatch.getTotalTimeMillis() < 10000, "Criação muito lenta");
        assertTrue(fetchWatch.getTotalTimeMillis() < 5000, "Busca muito lenta");
        assertTrue(reportWatch.getTotalTimeMillis() < 8000, "Relatório muito lento");

        System.out.println("✅ STRESS TEST CONCLUÍDO COM SUCESSO");
    }

    @Test
    @Order(12)
    @DisplayName("Performance: Memória - Verificar uso eficiente ao processar grandes volumes")
    void shouldUseMemoryEfficientlyWithLargeDataset() {
        Runtime runtime = Runtime.getRuntime();

        // Forçar GC antes do teste
        System.gc();
        long memoryBefore = runtime.totalMemory() - runtime.freeMemory();

        // Criar e processar 1000 despesas
        List<Expense> expenses = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            expenses.add(createRandomExpense());
        }
        expenseRepository.saveAll(expenses);

        List<ExpenseDTO> result = expenseService.getAllExpensesByClient(testClient.getId());

        long memoryAfter = runtime.totalMemory() - runtime.freeMemory();
        long memoryUsed = (memoryAfter - memoryBefore) / (1024 * 1024); // MB

        System.out.println("💾 Memória utilizada para 1000 registros: " + memoryUsed + " MB");

        assertEquals(1000, result.size());
        assertTrue(memoryUsed < 100, "Uso de memória muito alto: " + memoryUsed + "MB");
    }

    @Test
    @Order(13)
    @DisplayName("Performance: Throughput - Operações por segundo")
    void shouldMeasureThroughput() {
        int numberOfOperations = 100;

        StopWatch stopWatch = new StopWatch();
        stopWatch.start();

        for (int i = 0; i < numberOfOperations; i++) {
            Expense expense = createRandomExpense();
            ExpenseDTO created = expenseService.createExpense(expense);
            expenseService.getAllExpensesByClient(testClient.getId());
            expenseService.deleteExpense(created.getId());
        }

        stopWatch.stop();

        double seconds = stopWatch.getTotalTimeMillis() / 1000.0;
        double operationsPerSecond = numberOfOperations / seconds;
        double throughput = operationsPerSecond * 3; // 3 operações por ciclo

        System.out.println("📈 Throughput: " + String.format("%.2f", throughput) + " operações/segundo");
        System.out.println("⏱️ Tempo total: " + stopWatch.getTotalTimeMillis() + "ms");

        assertTrue(throughput > 50, "Throughput muito baixo: " + throughput + " ops/s");
    }

    // Método auxiliar
    private Expense createRandomExpense() {
        Expense expense = new Expense();
        expense.setDescription("Test Expense " + random.nextInt(10000));
        expense.setAmount(new BigDecimal(random.nextInt(1000) + 1 + ".00"));
        expense.setDateCreated(LocalDateTime.now());
        expense.setDatePaid(LocalDate.now().minusDays(random.nextInt(365)));

        ExpenseCategory[] categories = ExpenseCategory.values();
        expense.setCategory(categories[random.nextInt(categories.length)]);

        ExpensePaymentMethod[] methods = ExpensePaymentMethod.values();
        expense.setPaymentMethod(methods[random.nextInt(methods.length)]);

        String[] payers = {"João", "Maria", "Pedro", "Ana", "Carlos"};
        expense.setPayer(payers[random.nextInt(payers.length)]);

        expense.setClientId(testClient.getId());

        return expense;
    }
}
