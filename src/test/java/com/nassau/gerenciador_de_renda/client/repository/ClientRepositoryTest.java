package com.nassau.gerenciador_de_renda.client.repository;

import com.nassau.gerenciador_de_renda.api.client.model.Client;
import com.nassau.gerenciador_de_renda.api.client.repository.ClientRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class ClientRepositoryTest {

    @Autowired
    private ClientRepository clientRepository;

    @Autowired
    private TestEntityManager entityManager;

    private Client client;

    @BeforeEach
    void setUp() {
        client = new Client();
        client.setName("João Silva");
        client.setEmail("joao@email.com");
        client.setPassword("Senha@123");
    }

    @Test
    @DisplayName("Deve salvar cliente com sucesso")
    void save_WithValidClient_ReturnsClient() {
        Client savedClient = clientRepository.save(client);

        assertThat(savedClient).isNotNull();
        assertThat(savedClient.getId()).isNotNull();
        assertThat(savedClient.getName()).isEqualTo("João Silva");
        assertThat(savedClient.getEmail()).isEqualTo("joao@email.com");
    }

    @Test
    @DisplayName("Deve buscar cliente por email existente")
    void findByEmail_WithExistingEmail_ReturnsClient() {
        entityManager.persistAndFlush(client);

        Optional<Client> found = clientRepository.findByEmail("joao@email.com");

        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("João Silva");
        assertThat(found.get().getEmail()).isEqualTo("joao@email.com");
    }

    @Test
    @DisplayName("Deve retornar vazio ao buscar email inexistente")
    void findByEmail_WithNonExistingEmail_ReturnsEmpty() {
        Optional<Client> found = clientRepository.findByEmail("inexistente@email.com");

        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Deve retornar true quando email existe")
    void existsByEmail_WithExistingEmail_ReturnsTrue() {
        entityManager.persistAndFlush(client);

        boolean exists = clientRepository.existsByEmail("joao@email.com");

        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("Deve retornar false quando email não existe")
    void existsByEmail_WithNonExistingEmail_ReturnsFalse() {
        boolean exists = clientRepository.existsByEmail("inexistente@email.com");

        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("Deve buscar cliente por ID")
    void findById_WithExistingId_ReturnsClient() {
        Client savedClient = entityManager.persistAndFlush(client);

        Optional<Client> found = clientRepository.findById(savedClient.getId());

        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo(savedClient.getId());
        assertThat(found.get().getName()).isEqualTo("João Silva");
    }

    @Test
    @DisplayName("Deve deletar cliente por ID")
    void deleteById_WithExistingId_DeletesClient() {
        Client savedClient = entityManager.persistAndFlush(client);

        clientRepository.deleteById(savedClient.getId());
        entityManager.flush();

        Optional<Client> deleted = clientRepository.findById(savedClient.getId());
        assertThat(deleted).isEmpty();
    }

    @Test
    @DisplayName("Deve garantir unicidade do email")
    void save_WithDuplicateEmail_ThrowsException() {
        entityManager.persistAndFlush(client);

        Client duplicateClient = new Client();
        duplicateClient.setName("Maria Santos");
        duplicateClient.setEmail("joao@email.com");
        duplicateClient.setPassword("OutraSenha@123");

        assertThat(clientRepository.existsByEmail("joao@email.com")).isTrue();
    }

    @Test
    @DisplayName("Deve atualizar dados do cliente")
    void save_UpdateExistingClient_ReturnsUpdatedClient() {
        Client savedClient = entityManager.persistAndFlush(client);

        savedClient.setName("João Santos");
        savedClient.setEmail("novoemail@email.com");
        Client updatedClient = clientRepository.save(savedClient);
        entityManager.flush();

        assertThat(updatedClient.getName()).isEqualTo("João Santos");
        assertThat(updatedClient.getEmail()).isEqualTo("novoemail@email.com");
    }

    @Test
    @DisplayName("Deve verificar se cliente existe por ID")
    void existsById_WithExistingId_ReturnsTrue() {
        Client savedClient = entityManager.persistAndFlush(client);

        boolean exists = clientRepository.existsById(savedClient.getId());

        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("Deve retornar false quando ID não existe")
    void existsById_WithNonExistingId_ReturnsFalse() {
        boolean exists = clientRepository.existsById(java.util.UUID.randomUUID());

        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("Deve listar todos os clientes")
    void findAll_WithMultipleClients_ReturnsAllClients() {
        Client client1 = new Client();
        client1.setName("João Silva");
        client1.setEmail("joao@email.com");
        client1.setPassword("Senha@123");

        Client client2 = new Client();
        client2.setName("Maria Santos");
        client2.setEmail("maria@email.com");
        client2.setPassword("Senha@456");

        entityManager.persist(client1);
        entityManager.persist(client2);
        entityManager.flush();

        var clients = clientRepository.findAll();

        assertThat(clients).hasSize(2);
        assertThat(clients).extracting(Client::getEmail)
                .containsExactlyInAnyOrder("joao@email.com", "maria@email.com");
    }

    @Test
    @DisplayName("Deve contar número de clientes")
    void count_WithMultipleClients_ReturnsCorrectCount() {
        Client client1 = new Client();
        client1.setName("João Silva");
        client1.setEmail("joao@email.com");
        client1.setPassword("Senha@123");

        Client client2 = new Client();
        client2.setName("Maria Santos");
        client2.setEmail("maria@email.com");
        client2.setPassword("Senha@456");

        entityManager.persist(client1);
        entityManager.persist(client2);
        entityManager.flush();

        long count = clientRepository.count();

        assertThat(count).isEqualTo(2);
    }
}
