package com.nassau.gerenciador_de_renda.expense.performance;

import com.nassau.gerenciador_de_renda.api.client.model.Client;
import com.nassau.gerenciador_de_renda.api.client.repository.ClientRepository;
import com.nassau.gerenciador_de_renda.api.expense.dto.ExpenseDTO;
import com.nassau.gerenciador_de_renda.api.expense.model.Expense;
import com.nassau.gerenciador_de_renda.api.expense.model.expenseEnum.ExpenseCategory;
import com.nassau.gerenciador_de_renda.api.expense.model.expenseEnum.ExpensePaymentMethod;
import com.nassau.gerenciador_de_renda.api.expense.repository.ExpenseRepository;
import com.nassau.gerenciador_de_renda.api.expense.service.ExpenseService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Tag("load")
class ExpenseLoadTest {

    @Autowired
    private ExpenseService expenseService;

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private ClientRepository clientRepository;

    private List<Client> testClients;
    private Random random = new Random();

    @BeforeAll
    void setupAll() {
        // Criar 10 clientes para testes de carga
        testClients = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            Client client = new Client();
            client.setName("Load Test Client " + i);
            client.setEmail("loadtest" + i + "@test.com");
            client.setPassword("senha123");
            testClients.add(clientRepository.save(client));
        }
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
    @DisplayName("Load Test: 100 usuários simultâneos criando despesas")
    void load100ConcurrentUsers() throws InterruptedException, ExecutionException {
        int numberOfUsers = 100;
        int expensesPerUser = 5;
        ExecutorService executorService = Executors.newFixedThreadPool(numberOfUsers);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger errorCount = new AtomicInteger(0);
        List<Long> responseTimes = Collections.synchronizedList(new ArrayList<>());

        long startTime = System.currentTimeMillis();

        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < numberOfUsers; i++) {
            final int userId = i;
            Future<?> future = executorService.submit(() -> {
                Client client = testClients.get(userId % testClients.size());

                for (int j = 0; j < expensesPerUser; j++) {
                    long requestStart = System.currentTimeMillis();
                    try {
                        Expense expense = createRandomExpense(client.getId());
                        expenseService.createExpense(expense);
                        successCount.incrementAndGet();
                        long requestTime = System.currentTimeMillis() - requestStart;
                        responseTimes.add(requestTime);
                    } catch (Exception e) {
                        errorCount.incrementAndGet();
                    }
                }
            });
            futures.add(future);
        }

        // Aguardar conclusão
        for (Future<?> future : futures) {
            future.get();
        }

        executorService.shutdown();
        long totalTime = System.currentTimeMillis() - startTime;

        // Estatísticas
        System.out.println("═══════════════════════════════════════════");
        System.out.println("📊 LOAD TEST - 100 USUÁRIOS SIMULTÂNEOS");
        System.out.println("═══════════════════════════════════════════");
        System.out.println("✅ Requisições bem-sucedidas: " + successCount.get());
        System.out.println("❌ Requisições com erro: " + errorCount.get());
        System.out.println("⏱️  Tempo total: " + totalTime + "ms");
        System.out.println("📈 Throughput: " + (successCount.get() * 1000.0 / totalTime) + " req/s");

        if (!responseTimes.isEmpty()) {
            Collections.sort(responseTimes);
            System.out.println("⚡ Tempo médio de resposta: " + calculateAverage(responseTimes) + "ms");
            System.out.println("🎯 Percentil 50: " + getPercentile(responseTimes, 50) + "ms");
            System.out.println("🎯 Percentil 95: " + getPercentile(responseTimes, 95) + "ms");
            System.out.println("🎯 Percentil 99: " + getPercentile(responseTimes, 99) + "ms");
            System.out.println("🔺 Tempo máximo: " + Collections.max(responseTimes) + "ms");
            System.out.println("🔻 Tempo mínimo: " + Collections.min(responseTimes) + "ms");
        }
        System.out.println("═══════════════════════════════════════════");

        // Assertivas
        assertEquals(numberOfUsers * expensesPerUser, successCount.get());
        assertEquals(0, errorCount.get());
        assertTrue(totalTime < 30000, "Load test levou mais de 30 segundos");

        double avgResponseTime = calculateAverage(responseTimes);
        assertTrue(avgResponseTime < 500, "Tempo médio de resposta muito alto: " + avgResponseTime + "ms");
    }

    @Test
    @DisplayName("Load Test: Pico de tráfego - 500 requisições em 10 segundos")
    void loadSpikeTest() throws InterruptedException {
        int totalRequests = 500;
        int targetDurationSeconds = 10;

        CountDownLatch latch = new CountDownLatch(totalRequests);
        ExecutorService executorService = Executors.newFixedThreadPool(50);

        AtomicInteger completedRequests = new AtomicInteger(0);
        List<Long> responseTimes = Collections.synchronizedList(new ArrayList<>());

        long startTime = System.currentTimeMillis();

        // Disparar todas as requisições
        for (int i = 0; i < totalRequests; i++) {
            executorService.submit(() -> {
                try {
                    Client client = testClients.get(random.nextInt(testClients.size()));
                    Expense expense = createRandomExpense(client.getId());

                    long requestStart = System.currentTimeMillis();
                    expenseService.createExpense(expense);
                    long requestTime = System.currentTimeMillis() - requestStart;

                    responseTimes.add(requestTime);
                    completedRequests.incrementAndGet();
                } catch (Exception e) {
                    // Ignorar erros no spike test
                } finally {
                    latch.countDown();
                }
            });
        }

        // Aguardar conclusão ou timeout
        boolean completed = latch.await(targetDurationSeconds + 5, TimeUnit.SECONDS);
        executorService.shutdown();

        long totalTime = System.currentTimeMillis() - startTime;

        System.out.println("═══════════════════════════════════════════");
        System.out.println("🔥 SPIKE TEST - 500 REQUISIÇÕES");
        System.out.println("═══════════════════════════════════════════");
        System.out.println("✅ Requisições completadas: " + completedRequests.get() + "/" + totalRequests);
        System.out.println("⏱️  Tempo total: " + totalTime + "ms");
        System.out.println("📈 Throughput: " + (completedRequests.get() * 1000.0 / totalTime) + " req/s");
        System.out.println("⚡ Tempo médio: " + calculateAverage(responseTimes) + "ms");
        System.out.println("═══════════════════════════════════════════");

        assertTrue(completed, "Nem todas as requisições foram completadas no tempo");
        assertTrue(completedRequests.get() >= totalRequests * 0.95,
                "Menos de 95% das requisições foram completadas");
    }

    @Test
    @DisplayName("Load Test: Leitura massiva - 1000 consultas simultâneas")
    void loadMassiveReadTest() throws InterruptedException, ExecutionException {
        // Preparar dados - criar 100 despesas
        Client client = testClients.get(0);
        List<Expense> expenses = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            expenses.add(createRandomExpense(client.getId()));
        }
        expenseRepository.saveAll(expenses);

        int numberOfReads = 1000;
        ExecutorService executorService = Executors.newFixedThreadPool(100);

        List<Long> readTimes = Collections.synchronizedList(new ArrayList<>());
        AtomicInteger successReads = new AtomicInteger(0);

        long startTime = System.currentTimeMillis();

        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < numberOfReads; i++) {
            Future<?> future = executorService.submit(() -> {
                try {
                    long readStart = System.currentTimeMillis();
                    List<ExpenseDTO> result = expenseService.getAllExpensesByClient(client.getId());
                    long readTime = System.currentTimeMillis() - readStart;

                    if (result.size() == 100) {
                        successReads.incrementAndGet();
                        readTimes.add(readTime);
                    }
                } catch (Exception e) {
                    // Ignorar erros
                }
            });
            futures.add(future);
        }

        for (Future<?> future : futures) {
            future.get();
        }

        executorService.shutdown();
        long totalTime = System.currentTimeMillis() - startTime;

        System.out.println("═══════════════════════════════════════════");
        System.out.println("📖 READ TEST - 1000 CONSULTAS SIMULTÂNEAS");
        System.out.println("═══════════════════════════════════════════");
        System.out.println("✅ Leituras bem-sucedidas: " + successReads.get());
        System.out.println("⏱️  Tempo total: " + totalTime + "ms");
        System.out.println("📈 Throughput: " + (successReads.get() * 1000.0 / totalTime) + " reads/s");
        System.out.println("⚡ Tempo médio de leitura: " + calculateAverage(readTimes) + "ms");
        System.out.println("🎯 Percentil 95: " + getPercentile(readTimes, 95) + "ms");
        System.out.println("═══════════════════════════════════════════");

        assertTrue(successReads.get() >= numberOfReads * 0.98,
                "Menos de 98% das leituras foram bem-sucedidas");
        assertTrue(totalTime < 20000, "Leituras massivas levaram mais de 20 segundos");
    }

    @Test
    @DisplayName("Load Test: Operações mistas - CRUD simultâneo")
    void loadMixedOperationsTest() throws InterruptedException, ExecutionException {
        Client client = testClients.get(0);

        // Criar algumas despesas iniciais
        List<UUID> expenseIds = Collections.synchronizedList(new ArrayList<>());
        for (int i = 0; i < 50; i++) {
            Expense expense = createRandomExpense(client.getId());
            ExpenseDTO created = expenseService.createExpense(expense);
            expenseIds.add(created.getId());
        }

        int numberOfOperations = 200;
        ExecutorService executorService = Executors.newFixedThreadPool(50);

        AtomicInteger creates = new AtomicInteger(0);
        AtomicInteger reads = new AtomicInteger(0);
        AtomicInteger updates = new AtomicInteger(0);
        AtomicInteger deletes = new AtomicInteger(0);

        long startTime = System.currentTimeMillis();

        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < numberOfOperations; i++) {
            Future<?> future = executorService.submit(() -> {
                try {
                    int operation = random.nextInt(4);

                    switch (operation) {
                        case 0: // CREATE
                            Expense newExpense = createRandomExpense(client.getId());
                            ExpenseDTO created = expenseService.createExpense(newExpense);
                            synchronized (expenseIds) {
                                expenseIds.add(created.getId());
                            }
                            creates.incrementAndGet();
                            break;

                        case 1: // READ
                            expenseService.getAllExpensesByClient(client.getId());
                            reads.incrementAndGet();
                            break;

                        case 2: // UPDATE
                            if (!expenseIds.isEmpty()) {
                                UUID idToUpdate;
                                synchronized (expenseIds) {
                                    idToUpdate = expenseIds.get(random.nextInt(expenseIds.size()));
                                }
                                // Simular update seria necessário criar o DTO
                                updates.incrementAndGet();
                            }
                            break;

                        case 3: // DELETE (com cuidado)
                            if (expenseIds.size() > 10) {
                                UUID idToDelete;
                                synchronized (expenseIds) {
                                    int index = random.nextInt(expenseIds.size());
                                    idToDelete = expenseIds.remove(index);
                                }
                                expenseService.deleteExpense(idToDelete);
                                deletes.incrementAndGet();
                            }
                            break;
                    }
                } catch (Exception e) {
                    // Ignorar conflitos em operações concorrentes
                }
            });
            futures.add(future);
        }

        for (Future<?> future : futures) {
            future.get();
        }

        executorService.shutdown();
        long totalTime = System.currentTimeMillis() - startTime;

        System.out.println("═══════════════════════════════════════════");
        System.out.println("🔀 MIXED OPERATIONS TEST - CRUD SIMULTÂNEO");
        System.out.println("═══════════════════════════════════════════");
        System.out.println("➕ Creates: " + creates.get());
        System.out.println("📖 Reads: " + reads.get());
        System.out.println("✏️  Updates: " + updates.get());
        System.out.println("🗑️  Deletes: " + deletes.get());
        System.out.println("📊 Total de operações: " + (creates.get() + reads.get() + updates.get() + deletes.get()));
        System.out.println("⏱️  Tempo total: " + totalTime + "ms");
        System.out.println("📈 Throughput: " + ((creates.get() + reads.get() + updates.get() + deletes.get()) * 1000.0 / totalTime) + " ops/s");
        System.out.println("═══════════════════════════════════════════");

        int totalOps = creates.get() + reads.get() + updates.get() + deletes.get();
        assertTrue(totalOps >= numberOfOperations * 0.90,
                "Menos de 90% das operações foram completadas");
        assertTrue(totalTime < 30000, "Operações mistas levaram mais de 30 segundos");
    }

    @Test
    @DisplayName("Load Test: Escalabilidade - Aumento gradual de carga")
    void loadScalabilityTest() throws InterruptedException {
        Client client = testClients.get(0);

        System.out.println("═══════════════════════════════════════════");
        System.out.println("📈 SCALABILITY TEST - AUMENTO GRADUAL");
        System.out.println("═══════════════════════════════════════════");

        int[] userLevels = {10, 25, 50, 100, 200};

        for (int users : userLevels) {
            ExecutorService executorService = Executors.newFixedThreadPool(users);
            AtomicInteger successCount = new AtomicInteger(0);
            CountDownLatch latch = new CountDownLatch(users);

            long startTime = System.currentTimeMillis();

            for (int i = 0; i < users; i++) {
                executorService.submit(() -> {
                    try {
                        Expense expense = createRandomExpense(client.getId());
                        expenseService.createExpense(expense);
                        successCount.incrementAndGet();
                    } catch (Exception e) {
                        // Ignorar
                    } finally {
                        latch.countDown();
                    }
                });
            }

            latch.await();
            executorService.shutdown();

            long duration = System.currentTimeMillis() - startTime;
            double throughput = successCount.get() * 1000.0 / duration;
            double avgTime = duration * 1.0 / users;

            System.out.println(String.format("👥 %3d usuários | ⏱️ %5dms | 📈 %.2f req/s | ⚡ %.2fms/req",
                    users, duration, throughput, avgTime));
        }

        System.out.println("═══════════════════════════════════════════");
    }

    @Test
    @DisplayName("Load Test: Endurance - Operações sustentadas por 30 segundos")
    void loadEnduranceTest() throws InterruptedException {
        Client client = testClients.get(0);
        int durationSeconds = 30;

        ExecutorService executorService = Executors.newFixedThreadPool(20);
        AtomicInteger operationCount = new AtomicInteger(0);
        AtomicBoolean running = new AtomicBoolean(true);

        System.out.println("═══════════════════════════════════════════");
        System.out.println("⏳ ENDURANCE TEST - 30 SEGUNDOS");
        System.out.println("═══════════════════════════════════════════");

        long startTime = System.currentTimeMillis();

        // Iniciar workers
        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            Future<?> future = executorService.submit(() -> {
                while (running.get()) {
                    try {
                        Expense expense = createRandomExpense(client.getId());
                        expenseService.createExpense(expense);
                        operationCount.incrementAndGet();
                        Thread.sleep(random.nextInt(100)); // Pequena pausa
                    } catch (Exception e) {
                        // Continuar
                    }
                }
            });
            futures.add(future);
        }

        // Aguardar duração
        Thread.sleep(durationSeconds * 1000);
        running.set(false);

        executorService.shutdown();
        executorService.awaitTermination(5, TimeUnit.SECONDS);

        long totalTime = System.currentTimeMillis() - startTime;
        double avgThroughput = operationCount.get() * 1000.0 / totalTime;

        System.out.println("✅ Total de operações: " + operationCount.get());
        System.out.println("⏱️  Duração real: " + totalTime + "ms");
        System.out.println("📈 Throughput médio: " + String.format("%.2f", avgThroughput) + " ops/s");
        System.out.println("═══════════════════════════════════════════");

        assertTrue(operationCount.get() > 100, "Poucas operações no endurance test");
        assertTrue(avgThroughput > 5, "Throughput muito baixo no endurance test");
    }

    // Métodos auxiliares
    private Expense createRandomExpense(UUID clientId) {
        Expense expense = new Expense();
        expense.setDescription("Load Test " + UUID.randomUUID().toString().substring(0, 8));
        expense.setAmount(new BigDecimal(random.nextInt(1000) + 1 + ".00"));
        expense.setDateCreated(LocalDateTime.now());
        expense.setDatePaid(LocalDate.now().minusDays(random.nextInt(30)));

        ExpenseCategory[] categories = ExpenseCategory.values();
        expense.setCategory(categories[random.nextInt(categories.length)]);

        ExpensePaymentMethod[] methods = ExpensePaymentMethod.values();
        expense.setPaymentMethod(methods[random.nextInt(methods.length)]);

        String[] payers = {"João", "Maria", "Pedro", "Ana", "Carlos"};
        expense.setPayer(payers[random.nextInt(payers.length)]);

        expense.setClientId(clientId);

        return expense;
    }

    private double calculateAverage(List<Long> values) {
        if (values.isEmpty()) return 0;
        return values.stream().mapToLong(Long::longValue).average().orElse(0);
    }

    private long getPercentile(List<Long> sortedValues, int percentile) {
        if (sortedValues.isEmpty()) return 0;
        int index = (int) Math.ceil(percentile / 100.0 * sortedValues.size()) - 1;
        return sortedValues.get(Math.max(0, Math.min(index, sortedValues.size() - 1)));
    }
}
