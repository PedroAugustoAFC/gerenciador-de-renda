package com.nassau.gerenciador_de_renda.client.performance;

import com.nassau.gerenciador_de_renda.api.client.model.Client;
import com.nassau.gerenciador_de_renda.api.client.repository.ClientRepository;
import com.nassau.gerenciador_de_renda.api.client.service.ClientService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StopWatch;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("Testes de Performance - Cliente")
class ClientPerformanceTest {

    @Autowired
    private ClientService clientService;

    @Autowired
    private ClientRepository clientRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private static final String[] NOMES_VALIDOS = {
            "Ana Silva", "Bruno Costa", "Carlos Souza", "Diana Alves", "Eduardo Lima",
            "Fernanda Rocha", "Gabriel Santos", "Helena Dias", "Igor Ferreira", "Julia Martins",
            "Lucas Oliveira", "Maria Pereira", "Nicolas Gomes", "Olivia Ribeiro", "Pedro Castro",
            "Quiteria Nunes", "Rafael Cardoso", "Sandra Azevedo", "Tiago Monteiro", "Ursula Pinto",
            "Vitor Barros", "William Correia", "Xavier Teixeira", "Yasmin Mendes", "Zilda Carvalho",
            "André Moreira", "Beatriz Cunha", "Cristiano Soares", "Daniela Farias", "Elias Ramos",
            "Fabiana Lopes", "Gustavo Araújo", "Heloisa Campos", "Ivan Batista", "Joana Medeiros",
            "Kleber Nogueira", "Larissa Freitas", "Marcelo Duarte", "Natalia Cavalcanti", "Orlando Melo",
            "Patricia Guedes", "Quintino Tavares", "Rosana Bezerra", "Sergio Viana", "Tatiana Reis",
            "Ulisses Pires", "Vanessa Macedo", "Wagner Fernandes", "Xuxa Moraes", "Yara Fonseca",
            "Zacarias Amaral", "Alberto Brito", "Barbara Coelho", "Caio Barbosa", "Debora Miranda",
            "Emerson Caldeira", "Fatima Borges", "Gilberto Pacheco", "Henrique Braga", "Isabela Franco",
            "Jorge Alcantara", "Katia Rangel", "Leonardo Xavier", "Monica Vieira", "Nelson Torres",
            "Olga Siqueira", "Paulo Cesar", "Quezia Porto", "Roberto Dantas", "Silvia Andrade",
            "Tadeu Rezende", "Urania Marques", "Vicente Sampaio", "Wanda Lacerda", "Xuxa Esteves",
            "Yvone Prado", "Zuleica Moura", "Adriano Furtado", "Bianca Matos", "Cesar Peixoto",
            "Denise Carneiro", "Erico Magalhães", "Francisca Cabral", "Geraldo Assunção", "Hilda Bastos",
            "Ivo Nascimento", "Jaqueline Marinho", "Klaus Rodrigues", "Livia Santana", "Mauricio Leite",
            "Neuza Queiroz", "Otavio Figueiredo", "Pamela Senna", "Quirino Maciel", "Rita Barreto",
            "Saulo Valadares", "Teresa Aguiar", "Urbano Falcão", "Vera Lúcia", "Wanderley Silva",
            "Xenia Paiva", "Yuri Bispo", "Zelia Teles"
    };

    @BeforeEach
    @Transactional
    void setUp() {
        clientRepository.deleteAll();
    }

    @Test
    @DisplayName("Deve criar múltiplos clientes em tempo aceitável")
    @Transactional
    void shouldCreateMultipleClientsInAcceptableTime() {
        StopWatch stopWatch = new StopWatch();
        stopWatch.start();

        int numberOfClients = 100;
        List<Client> clients = new ArrayList<>();

        for (int i = 0; i < numberOfClients; i++) {
            Client client = new Client();
            client.setName(NOMES_VALIDOS[i % NOMES_VALIDOS.length]);
            client.setEmail("cliente" + i + "@email.com");
            client.setPassword("Password@" + i);
            clients.add(client);
        }

        clients.forEach(clientService::createClient);

        stopWatch.stop();
        long totalTime = stopWatch.getTotalTimeMillis();

        assertTrue(totalTime < 13000,
                "Criação de " + numberOfClients + " clientes levou mais que 10 segundos: " + totalTime + "ms");

        assertEquals(numberOfClients, clientRepository.count());

        System.out.println("Tempo para criar " + numberOfClients + " clientes: " + totalTime + "ms");
        System.out.println("Média por cliente: " + (totalTime / numberOfClients) + "ms");
    }

    @Test
    @DisplayName("Deve criar clientes em lote eficientemente")
    @Transactional
    void shouldCreateClientsBatchEfficiently() {
        StopWatch stopWatch = new StopWatch();
        stopWatch.start();

        int numberOfClients = 50;
        List<Client> clients = new ArrayList<>();

        for (int i = 0; i < numberOfClients; i++) {
            Client client = new Client();
            client.setName(NOMES_VALIDOS[i % NOMES_VALIDOS.length]);
            client.setEmail("lote" + i + "@email.com");
            client.setPassword(passwordEncoder.encode("Password@" + i));
            clients.add(client);
        }

        clientRepository.saveAll(clients);

        stopWatch.stop();
        long batchTime = stopWatch.getTotalTimeMillis();

        assertEquals(numberOfClients, clientRepository.count());

        System.out.println("Tempo para salvar " + numberOfClients + " clientes em lote: " + batchTime + "ms");

        assertTrue(batchTime < 5000, "Operação em lote levou muito tempo: " + batchTime + "ms");
    }

    @Test
    @DisplayName("Deve buscar clientes concorrentemente sem problemas")
    void shouldFindClientsConcurrentlyWithoutIssues() throws Exception {
        List<UUID> clientIds = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            Client client = new Client();
            client.setName(NOMES_VALIDOS[i]);
            client.setEmail("concorrente" + i + "@email.com");
            client.setPassword(passwordEncoder.encode("Password@" + i));
            Client saved = clientRepository.save(client);
            clientIds.add(saved.getId());
        }

        ExecutorService executor = Executors.newFixedThreadPool(10);
        StopWatch stopWatch = new StopWatch();
        stopWatch.start();

        List<CompletableFuture<Void>> futures = new ArrayList<>();
        int numberOfSearches = 100;

        for (int i = 0; i < numberOfSearches; i++) {
            UUID clientId = clientIds.get(i % clientIds.size());
            CompletableFuture<Void> future = CompletableFuture.runAsync(() -> {
                assertDoesNotThrow(() -> clientService.getClientById(clientId));
            }, executor);
            futures.add(future);
        }

        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        stopWatch.stop();
        long totalTime = stopWatch.getTotalTimeMillis();

        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);

        assertTrue(totalTime < 5000,
                numberOfSearches + " buscas concorrentes levaram mais que 5 segundos: " + totalTime + "ms");

        System.out.println("Tempo para " + numberOfSearches + " buscas concorrentes: " + totalTime + "ms");
        System.out.println("Média por busca: " + (totalTime / numberOfSearches) + "ms");
    }

    @Test
    @DisplayName("Deve buscar cliente por email rapidamente")
    void shouldFindClientByEmailQuickly() {
        Client client = new Client();
        client.setName("Maria Silva");
        client.setEmail("rapido@email.com");
        client.setPassword(passwordEncoder.encode("Password@123"));
        clientRepository.save(client);

        StopWatch stopWatch = new StopWatch();
        stopWatch.start();

        for (int i = 0; i < 50; i++) {
            assertDoesNotThrow(() -> clientService.getClientByEmail("rapido@email.com"));
        }

        stopWatch.stop();
        long totalTime = stopWatch.getTotalTimeMillis();

        assertTrue(totalTime < 2000, "50 buscas por email levaram muito tempo: " + totalTime + "ms");

        System.out.println("Tempo para 50 buscas por email: " + totalTime + "ms");
    }

    @Test
    @DisplayName("Deve atualizar múltiplos clientes eficientemente")
    @Transactional
    void shouldUpdateMultipleClientsEfficiently() {
        List<UUID> clientIds = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            Client client = new Client();
            client.setName(NOMES_VALIDOS[i]);
            client.setEmail("update" + i + "@email.com");
            client.setPassword(passwordEncoder.encode("Password@" + i));
            Client saved = clientRepository.save(client);
            clientIds.add(saved.getId());
        }

        StopWatch stopWatch = new StopWatch();
        stopWatch.start();

        for (int i = 0; i < clientIds.size(); i++) {
            UUID id = clientIds.get(i);
            Client client = clientRepository.findById(id).orElseThrow();
            client.setName(NOMES_VALIDOS[(i + 20) % NOMES_VALIDOS.length]);
            clientRepository.save(client);
        }

        stopWatch.stop();
        long totalTime = stopWatch.getTotalTimeMillis();

        assertTrue(totalTime < 3000, "Atualização de 20 clientes levou muito tempo: " + totalTime + "ms");

        System.out.println("Tempo para atualizar 20 clientes: " + totalTime + "ms");
    }

    @Test
    @DisplayName("Deve deletar múltiplos clientes rapidamente")
    @Transactional
    void shouldDeleteMultipleClientsQuickly() {
        List<UUID> clientIds = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            Client client = new Client();
            client.setName(NOMES_VALIDOS[i]);
            client.setEmail("delete" + i + "@email.com");
            client.setPassword(passwordEncoder.encode("Password@" + i));
            Client saved = clientRepository.save(client);
            clientIds.add(saved.getId());
        }

        assertEquals(30, clientRepository.count());

        StopWatch stopWatch = new StopWatch();
        stopWatch.start();

        clientIds.forEach(clientService::deleteClient);

        stopWatch.stop();
        long totalTime = stopWatch.getTotalTimeMillis();

        assertEquals(0, clientRepository.count());
        assertTrue(totalTime < 2000, "Deleção de 30 clientes levou muito tempo: " + totalTime + "ms");

        System.out.println("Tempo para deletar 30 clientes: " + totalTime + "ms");
    }

    @Test
    @DisplayName("Deve lidar com queries complexas de forma eficiente")
    void shouldHandleComplexQueriesEfficiently() {
        for (int i = 0; i < 50; i++) {
            Client client = new Client();
            client.setName(NOMES_VALIDOS[i % NOMES_VALIDOS.length]);
            client.setEmail("query" + i + "@email.com");
            client.setPassword(passwordEncoder.encode("Password@" + i));
            clientRepository.save(client);
        }

        StopWatch stopWatch = new StopWatch();
        stopWatch.start();

        for (int i = 0; i < 50; i++) {
            clientRepository.findByEmail("query" + i + "@email.com");
            clientRepository.existsByEmail("query" + i + "@email.com");
        }

        stopWatch.stop();
        long totalTime = stopWatch.getTotalTimeMillis();

        assertTrue(totalTime < 3000, "100 queries complexas levaram muito tempo: " + totalTime + "ms");

        System.out.println("Tempo para 100 queries: " + totalTime + "ms");
    }

    @Test
    @DisplayName("Deve medir tempo de resposta médio por operação")
    @Transactional
    void shouldMeasureAverageResponseTime() {
        List<Long> createTimes = new ArrayList<>();
        List<Long> readTimes = new ArrayList<>();

        for (int i = 0; i < 10; i++) {
            StopWatch createWatch = new StopWatch();
            createWatch.start();

            Client client = new Client();
            client.setName(NOMES_VALIDOS[i]);
            client.setEmail("media" + i + "@email.com");
            client.setPassword("Password@" + i);
            clientService.createClient(client);

            createWatch.stop();
            createTimes.add(createWatch.getTotalTimeMillis());

            StopWatch readWatch = new StopWatch();
            readWatch.start();

            clientService.getClientByEmail("media" + i + "@email.com");

            readWatch.stop();
            readTimes.add(readWatch.getTotalTimeMillis());
        }

        double avgCreate = createTimes.stream().mapToLong(Long::longValue).average().orElse(0);
        double avgRead = readTimes.stream().mapToLong(Long::longValue).average().orElse(0);

        System.out.println("Tempo médio de criação: " + avgCreate + "ms");
        System.out.println("Tempo médio de leitura: " + avgRead + "ms");

        assertTrue(avgCreate < 1000, "Tempo médio de criação muito alto: " + avgCreate + "ms");
        assertTrue(avgRead < 100, "Tempo médio de leitura muito alto: " + avgRead + "ms");
    }

    @Test
    @DisplayName("Deve validar verificação de email existente com performance adequada")
    void shouldValidateEmailExistenceCheckPerformance() {
        for (int i = 0; i < 20; i++) {
            Client client = new Client();
            client.setName(NOMES_VALIDOS[i]);
            client.setEmail("existe" + i + "@email.com");
            client.setPassword(passwordEncoder.encode("Password@" + i));
            clientRepository.save(client);
        }

        StopWatch stopWatch = new StopWatch();
        stopWatch.start();

        for (int i = 0; i < 100; i++) {
            clientRepository.existsByEmail("existe" + (i % 20) + "@email.com");
        }

        stopWatch.stop();
        long totalTime = stopWatch.getTotalTimeMillis();

        assertTrue(totalTime < 1000, "100 verificações de existência levaram muito tempo: " + totalTime + "ms");

        System.out.println("Tempo para 100 verificações de existência: " + totalTime + "ms");
    }

    @Test
    @DisplayName("Deve processar operações mistas com performance adequada")
    @Transactional
    void shouldProcessMixedOperationsWithAdequatePerformance() {
        StopWatch stopWatch = new StopWatch();
        stopWatch.start();

        List<UUID> clientIds = new ArrayList<>();

        // Criar 10 clientes
        for (int i = 0; i < 10; i++) {
            Client client = new Client();
            client.setName(NOMES_VALIDOS[i]);
            client.setEmail("misto" + i + "@email.com");
            client.setPassword("Password@" + i);
            Client saved = clientRepository.save(client);
            clientIds.add(saved.getId());
        }

        // Buscar 10 vezes
        for (int i = 0; i < 10; i++) {
            clientService.getClientById(clientIds.get(i));
        }

        // Atualizar 5 clientes
        for (int i = 0; i < 5; i++) {
            Client client = clientRepository.findById(clientIds.get(i)).orElseThrow();
            client.setName(NOMES_VALIDOS[i + 10]);
            clientRepository.save(client);
        }

        // Deletar 3 clientes
        for (int i = 0; i < 3; i++) {
            clientService.deleteClient(clientIds.get(i));
        }

        stopWatch.stop();
        long totalTime = stopWatch.getTotalTimeMillis();

        assertTrue(totalTime < 5000, "Operações mistas levaram muito tempo: " + totalTime + "ms");

        System.out.println("Tempo para operações mistas (10 create + 10 read + 5 update + 3 delete): " + totalTime + "ms");
    }
}
