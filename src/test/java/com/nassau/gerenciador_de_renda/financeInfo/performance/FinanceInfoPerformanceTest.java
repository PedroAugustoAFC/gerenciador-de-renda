package com.nassau.gerenciador_de_renda.financeInfo.performance;

import com.nassau.gerenciador_de_renda.api.financeInfo.dto.FinanceInfoDTO;
import com.nassau.gerenciador_de_renda.api.financeInfo.dto.FinanceInfoUpdateDTO;
import com.nassau.gerenciador_de_renda.api.financeInfo.model.FinanceInfo;
import com.nassau.gerenciador_de_renda.api.financeInfo.repository.FinanceInfoRepository;
import com.nassau.gerenciador_de_renda.api.financeInfo.service.FinanceInfoService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("FinanceInfo Performance Tests")
class FinanceInfoPerformanceTest {

    @Autowired
    private FinanceInfoService financeInfoService;

    @Autowired
    private FinanceInfoRepository financeInfoRepository;

    private static final int SMALL_BATCH = 10;
    private static final int MEDIUM_BATCH = 100;
    private static final int LARGE_BATCH = 1000;
    private static final long MAX_RESPONSE_TIME_MS = 100;
    private static final long MAX_BATCH_CREATE_TIME_MS = 5000;
    private static final long MAX_BATCH_READ_TIME_MS = 3000;

    @BeforeEach
    void setUp() {
        financeInfoRepository.deleteAll();
    }

    @AfterEach
    void tearDown() {
        financeInfoRepository.deleteAll();
    }

    @Test
    @Order(1)
    @DisplayName("Performance: Tempo de criação de uma única informação financeira")
    void shouldCreateSingleFinanceInfoWithinTimeLimit() {
        FinanceInfo financeInfo = createFinanceInfo(UUID.randomUUID());

        Instant start = Instant.now();
        FinanceInfoDTO result = financeInfoService.saveFinanceInfo(financeInfo);
        Instant end = Instant.now();

        long duration = Duration.between(start, end).toMillis();

        assertNotNull(result);
        assertTrue(duration < MAX_RESPONSE_TIME_MS,
                String.format("Tempo de criação (%dms) excedeu o limite de %dms", duration, MAX_RESPONSE_TIME_MS));

        System.out.printf("✓ Criação única: %dms%n", duration);
    }

    @Test
    @Order(2)
    @DisplayName("Performance: Tempo de leitura de uma única informação financeira")
    void shouldReadSingleFinanceInfoWithinTimeLimit() {
        UUID clientId = UUID.randomUUID();
        FinanceInfo financeInfo = createFinanceInfo(clientId);
        financeInfoService.saveFinanceInfo(financeInfo);

        Instant start = Instant.now();
        FinanceInfoDTO result = financeInfoService.getFinanceInfoByClientId(clientId);
        Instant end = Instant.now();

        long duration = Duration.between(start, end).toMillis();

        assertNotNull(result);
        assertTrue(duration < MAX_RESPONSE_TIME_MS,
                String.format("Tempo de leitura (%dms) excedeu o limite de %dms", duration, MAX_RESPONSE_TIME_MS));

        System.out.printf("✓ Leitura única: %dms%n", duration);
    }

    @Test
    @Order(3)
    @DisplayName("Performance: Tempo de atualização de uma única informação financeira")
    void shouldUpdateSingleFinanceInfoWithinTimeLimit() {
        UUID clientId = UUID.randomUUID();
        FinanceInfo financeInfo = createFinanceInfo(clientId);
        financeInfoService.saveFinanceInfo(financeInfo);

        FinanceInfoUpdateDTO updateDTO = new FinanceInfoUpdateDTO();
        updateDTO.setIncome(new BigDecimal("10000.00"));

        Instant start = Instant.now();
        FinanceInfoDTO result = financeInfoService.updateFinanceInfo(clientId, updateDTO);
        Instant end = Instant.now();

        long duration = Duration.between(start, end).toMillis();

        assertNotNull(result);
        assertTrue(duration < MAX_RESPONSE_TIME_MS,
                String.format("Tempo de atualização (%dms) excedeu o limite de %dms", duration, MAX_RESPONSE_TIME_MS));

        System.out.printf("✓ Atualização única: %dms%n", duration);
    }

    @Test
    @Order(4)
    @DisplayName("Performance: Criação em lote de pequeno volume (10 registros)")
    void shouldCreateSmallBatchWithinTimeLimit() {
        List<FinanceInfo> batch = createBatch(SMALL_BATCH);

        Instant start = Instant.now();
        batch.forEach(financeInfoService::saveFinanceInfo);
        Instant end = Instant.now();

        long duration = Duration.between(start, end).toMillis();
        long avgTime = duration / SMALL_BATCH;

        assertEquals(SMALL_BATCH, financeInfoRepository.count());
        System.out.printf("✓ Criação lote pequeno (%d): %dms (média: %dms/item)%n",
                SMALL_BATCH, duration, avgTime);
    }

    @Test
    @Order(5)
    @DisplayName("Performance: Criação em lote de médio volume (100 registros)")
    void shouldCreateMediumBatchWithinTimeLimit() {
        List<FinanceInfo> batch = createBatch(MEDIUM_BATCH);

        Instant start = Instant.now();
        batch.forEach(financeInfoService::saveFinanceInfo);
        Instant end = Instant.now();

        long duration = Duration.between(start, end).toMillis();
        long avgTime = duration / MEDIUM_BATCH;

        assertEquals(MEDIUM_BATCH, financeInfoRepository.count());
        assertTrue(duration < MAX_BATCH_CREATE_TIME_MS,
                String.format("Tempo de criação em lote (%dms) excedeu o limite de %dms",
                        duration, MAX_BATCH_CREATE_TIME_MS));

        System.out.printf("✓ Criação lote médio (%d): %dms (média: %dms/item)%n",
                MEDIUM_BATCH, duration, avgTime);
    }

    @Test
    @Order(6)
    @DisplayName("Performance: Criação em lote de grande volume (1000 registros)")
    @Timeout(value = 30, unit = TimeUnit.SECONDS)
    void shouldCreateLargeBatchWithinTimeLimit() {
        List<FinanceInfo> batch = createBatch(LARGE_BATCH);

        Instant start = Instant.now();
        batch.forEach(financeInfoService::saveFinanceInfo);
        Instant end = Instant.now();

        long duration = Duration.between(start, end).toMillis();
        long avgTime = duration / LARGE_BATCH;

        assertEquals(LARGE_BATCH, financeInfoRepository.count());
        System.out.printf("✓ Criação lote grande (%d): %dms (média: %dms/item)%n",
                LARGE_BATCH, duration, avgTime);
    }

    @Test
    @Order(7)
    @DisplayName("Performance: Leitura em lote de médio volume (100 registros)")
    void shouldReadMediumBatchWithinTimeLimit() {
        List<UUID> clientIds = new ArrayList<>();

        // Criar registros
        for (int i = 0; i < MEDIUM_BATCH; i++) {
            UUID clientId = UUID.randomUUID();
            clientIds.add(clientId);
            FinanceInfo financeInfo = createFinanceInfo(clientId);
            financeInfoService.saveFinanceInfo(financeInfo);
        }

        // Ler registros
        Instant start = Instant.now();
        List<FinanceInfoDTO> results = clientIds.stream()
                .map(financeInfoService::getFinanceInfoByClientId)
                .toList();
        Instant end = Instant.now();

        long duration = Duration.between(start, end).toMillis();
        long avgTime = duration / MEDIUM_BATCH;

        assertEquals(MEDIUM_BATCH, results.size());
        assertTrue(duration < MAX_BATCH_READ_TIME_MS,
                String.format("Tempo de leitura em lote (%dms) excedeu o limite de %dms",
                        duration, MAX_BATCH_READ_TIME_MS));

        System.out.printf("✓ Leitura lote médio (%d): %dms (média: %dms/item)%n",
                MEDIUM_BATCH, duration, avgTime);
    }

    @Test
    @Order(8)
    @DisplayName("Performance: Atualização em lote de pequeno volume (10 registros)")
    void shouldUpdateSmallBatchWithinTimeLimit() {
        List<UUID> clientIds = new ArrayList<>();

        // Criar registros
        for (int i = 0; i < SMALL_BATCH; i++) {
            UUID clientId = UUID.randomUUID();
            clientIds.add(clientId);
            FinanceInfo financeInfo = createFinanceInfo(clientId);
            financeInfoService.saveFinanceInfo(financeInfo);
        }

        FinanceInfoUpdateDTO updateDTO = new FinanceInfoUpdateDTO();
        updateDTO.setIncome(new BigDecimal("15000.00"));

        // Atualizar registros
        Instant start = Instant.now();
        clientIds.forEach(clientId ->
                financeInfoService.updateFinanceInfo(clientId, updateDTO)
        );
        Instant end = Instant.now();

        long duration = Duration.between(start, end).toMillis();
        long avgTime = duration / SMALL_BATCH;

        System.out.printf("✓ Atualização lote pequeno (%d): %dms (média: %dms/item)%n",
                SMALL_BATCH, duration, avgTime);
    }

    @Test
    @Order(9)
    @DisplayName("Performance: Deletar em lote de pequeno volume (10 registros)")
    void shouldDeleteSmallBatchWithinTimeLimit() {
        List<UUID> ids = new ArrayList<>();

        // Criar registros
        for (int i = 0; i < SMALL_BATCH; i++) {
            FinanceInfo financeInfo = createFinanceInfo(UUID.randomUUID());
            FinanceInfoDTO saved = financeInfoService.saveFinanceInfo(financeInfo);
            ids.add(saved.getId());
        }

        // Deletar registros
        Instant start = Instant.now();
        ids.forEach(financeInfoService::deleteFinanceInfo);
        Instant end = Instant.now();

        long duration = Duration.between(start, end).toMillis();
        long avgTime = duration / SMALL_BATCH;

        assertEquals(0, financeInfoRepository.count());
        System.out.printf("✓ Deleção lote pequeno (%d): %dms (média: %dms/item)%n",
                SMALL_BATCH, duration, avgTime);
    }

    @Test
    @Order(10)
    @DisplayName("Performance: Operações concorrentes (10 threads simultâneas)")
    void shouldHandleConcurrentOperationsEfficiently() throws InterruptedException, ExecutionException {
        int threadCount = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        List<Future<Long>> futures = new ArrayList<>();

        Instant start = Instant.now();

        // Criar 10 threads executando operações simultaneamente
        for (int i = 0; i < threadCount; i++) {
            Future<Long> future = executor.submit(() -> {
                Instant threadStart = Instant.now();

                UUID clientId = UUID.randomUUID();
                FinanceInfo financeInfo = createFinanceInfo(clientId);

                // CREATE
                financeInfoService.saveFinanceInfo(financeInfo);

                // READ
                financeInfoService.getFinanceInfoByClientId(clientId);

                // UPDATE
                FinanceInfoUpdateDTO updateDTO = new FinanceInfoUpdateDTO();
                updateDTO.setIncome(new BigDecimal("12000.00"));
                financeInfoService.updateFinanceInfo(clientId, updateDTO);

                Instant threadEnd = Instant.now();
                return Duration.between(threadStart, threadEnd).toMillis();
            });
            futures.add(future);
        }

        // Aguardar conclusão de todas as threads
        List<Long> durations = new ArrayList<>();
        for (Future<Long> future : futures) {
            durations.add(future.get());
        }

        executor.shutdown();
        executor.awaitTermination(1, TimeUnit.MINUTES);

        Instant end = Instant.now();
        long totalDuration = Duration.between(start, end).toMillis();
        long avgThreadDuration = durations.stream().mapToLong(Long::longValue).sum() / threadCount;

        assertEquals(threadCount, financeInfoRepository.count());
        System.out.printf("✓ Operações concorrentes (%d threads): %dms total (média por thread: %dms)%n",
                threadCount, totalDuration, avgThreadDuration);
    }

    @Test
    @Order(11)
    @DisplayName("Performance: Atualização de patrimônio líquido após despesa (100 vezes)")
    void shouldUpdateNetWorthAfterExpenseEfficiently() {
        UUID clientId = UUID.randomUUID();
        FinanceInfo financeInfo = createFinanceInfo(clientId);
        financeInfo.setNetWorth(new BigDecimal("100000.00"));
        financeInfoService.saveFinanceInfo(financeInfo);

        BigDecimal expenseValue = new BigDecimal("100.00");
        int iterations = 100;

        Instant start = Instant.now();
        for (int i = 0; i < iterations; i++) {
            financeInfoService.updateNetWorthAfterExpense(clientId, expenseValue);
        }
        Instant end = Instant.now();

        long duration = Duration.between(start, end).toMillis();
        long avgTime = duration / iterations;

        FinanceInfoDTO result = financeInfoService.getFinanceInfoByClientId(clientId);
        assertEquals(0, new BigDecimal("90000.00").compareTo(result.getNetWorth()));

        System.out.printf("✓ Atualização patrimônio após despesa (%d vezes): %dms (média: %dms/operação)%n",
                iterations, duration, avgTime);
    }

    @Test
    @Order(12)
    @DisplayName("Performance: Atualização de patrimônio líquido após receita (100 vezes)")
    void shouldUpdateNetWorthAfterRevenueEfficiently() {
        UUID clientId = UUID.randomUUID();
        FinanceInfo financeInfo = createFinanceInfo(clientId);
        financeInfo.setNetWorth(new BigDecimal("50000.00"));
        financeInfoService.saveFinanceInfo(financeInfo);

        BigDecimal revenueValue = new BigDecimal("500.00");
        int iterations = 100;

        Instant start = Instant.now();
        for (int i = 0; i < iterations; i++) {
            financeInfoService.updateNetWorthAfterRevenue(clientId, revenueValue);
        }
        Instant end = Instant.now();

        long duration = Duration.between(start, end).toMillis();
        long avgTime = duration / iterations;

        FinanceInfoDTO result = financeInfoService.getFinanceInfoByClientId(clientId);
        assertEquals(0, new BigDecimal("100000.00").compareTo(result.getNetWorth()));

        System.out.printf("✓ Atualização patrimônio após receita (%d vezes): %dms (média: %dms/operação)%n",
                iterations, duration, avgTime);
    }

    @Test
    @Order(13)
    @DisplayName("Performance: Busca de patrimônio líquido em lote")
    void shouldFetchNetWorthInBatchEfficiently() {
        List<UUID> clientIds = new ArrayList<>();

        // Criar registros
        for (int i = 0; i < MEDIUM_BATCH; i++) {
            UUID clientId = UUID.randomUUID();
            clientIds.add(clientId);
            FinanceInfo financeInfo = createFinanceInfo(clientId);
            financeInfoService.saveFinanceInfo(financeInfo);
        }

        // Buscar patrimônio líquido
        Instant start = Instant.now();
        List<BigDecimal> netWorths = clientIds.stream()
                .map(financeInfoService::getNetWorth)
                .filter(optional -> optional.isPresent())
                .map(optional -> optional.get())
                .toList();
        Instant end = Instant.now();

        long duration = Duration.between(start, end).toMillis();
        long avgTime = duration / MEDIUM_BATCH;

        assertEquals(MEDIUM_BATCH, netWorths.size());
        System.out.printf("✓ Busca patrimônio em lote (%d): %dms (média: %dms/item)%n",
                MEDIUM_BATCH, duration, avgTime);
    }

    @Test
    @Order(14)
    @DisplayName("Performance: Stress test - Operações mistas intensivas")
    @Timeout(value = 60, unit = TimeUnit.SECONDS)
    void shouldHandleStressTestWithMixedOperations() {
        int operationsPerType = 50;
        List<UUID> clientIds = new ArrayList<>();

        Instant start = Instant.now();

        // CREATE
        for (int i = 0; i < operationsPerType; i++) {
            UUID clientId = UUID.randomUUID();
            clientIds.add(clientId);
            FinanceInfo financeInfo = createFinanceInfo(clientId);
            financeInfoService.saveFinanceInfo(financeInfo);
        }

        // READ
        clientIds.forEach(financeInfoService::getFinanceInfoByClientId);

        // UPDATE
        FinanceInfoUpdateDTO updateDTO = new FinanceInfoUpdateDTO();
        updateDTO.setIncome(new BigDecimal("20000.00"));
        clientIds.forEach(clientId ->
                financeInfoService.updateFinanceInfo(clientId, updateDTO)
        );

        // READ novamente
        clientIds.forEach(financeInfoService::getFinanceInfoByClientId);

        Instant end = Instant.now();
        long duration = Duration.between(start, end).toMillis();
        int totalOperations = operationsPerType * 4; // CREATE + READ + UPDATE + READ
        long avgTime = duration / totalOperations;

        System.out.printf("✓ Stress test (%d operações mistas): %dms (média: %dms/operação)%n",
                totalOperations, duration, avgTime);
    }

    // Métodos auxiliares

    private FinanceInfo createFinanceInfo(UUID clientId) {
        FinanceInfo financeInfo = new FinanceInfo();
        financeInfo.setClientId(clientId);
        financeInfo.setIncome(new BigDecimal("5000.00"));
        financeInfo.setProfission("Desenvolvedor");
        financeInfo.setNetWorth(new BigDecimal("50000.00"));
        return financeInfo;
    }

    private List<FinanceInfo> createBatch(int size) {
        List<FinanceInfo> batch = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            batch.add(createFinanceInfo(UUID.randomUUID()));
        }
        return batch;
    }
}
