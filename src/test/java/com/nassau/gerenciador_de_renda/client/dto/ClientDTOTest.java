package com.nassau.gerenciador_de_renda.client.dto;

import com.nassau.gerenciador_de_renda.api.client.dto.ClientDTO;
import com.nassau.gerenciador_de_renda.api.client.model.Client;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ClientDTOTest {

    private Client client;
    private UUID clientId;

    @BeforeEach
    void setUp() {
        clientId = UUID.randomUUID();
        client = new Client();
        client.setId(clientId);
        client.setName("João Silva");
        client.setEmail("joao@email.com");
        client.setPassword("Senha@123");
    }

    @Test
    @DisplayName("Deve criar ClientDTO vazio")
    void constructor_NoArgs_CreatesEmptyDTO() {
        ClientDTO dto = new ClientDTO();

        assertThat(dto).isNotNull();
        assertThat(dto.getId()).isNull();
        assertThat(dto.getName()).isNull();
        assertThat(dto.getEmail()).isNull();
    }

    @Test
    @DisplayName("Deve criar ClientDTO a partir de Client")
    void constructor_WithClient_CopiesAllFields() {
        ClientDTO dto = new ClientDTO(client);

        assertThat(dto).isNotNull();
        assertThat(dto.getId()).isEqualTo(clientId);
        assertThat(dto.getName()).isEqualTo("João Silva");
        assertThat(dto.getEmail()).isEqualTo("joao@email.com");
    }

    @Test
    @DisplayName("Não deve expor senha no DTO")
    void constructor_WithClient_DoesNotExposePassword() {
        ClientDTO dto = new ClientDTO(client);

        assertThat(dto).isNotNull();
        assertThat(dto.toString()).doesNotContain("Senha@123");
        assertThat(dto.toString()).doesNotContain("password");
    }

    @Test
    @DisplayName("Deve usar getters e setters corretamente")
    void testGettersAndSetters() {
        ClientDTO dto = new ClientDTO();
        UUID newId = UUID.randomUUID();

        dto.setId(newId);
        dto.setName("Maria Santos");
        dto.setEmail("maria@email.com");

        assertThat(dto.getId()).isEqualTo(newId);
        assertThat(dto.getName()).isEqualTo("Maria Santos");
        assertThat(dto.getEmail()).isEqualTo("maria@email.com");
    }

    @Test
    @DisplayName("Deve comparar dois ClientDTOs iguais")
    void equals_WithSameData_ReturnsTrue() {
        ClientDTO dto1 = new ClientDTO(client);
        ClientDTO dto2 = new ClientDTO(client);

        assertThat(dto1).isEqualTo(dto2);
    }

    @Test
    @DisplayName("Deve manter consistência de hashCode")
    void hashCode_WithSameData_ReturnsSameHashCode() {
        ClientDTO dto1 = new ClientDTO(client);
        ClientDTO dto2 = new ClientDTO(client);

        assertThat(dto1.hashCode()).isEqualTo(dto2.hashCode());
    }

    @Test
    @DisplayName("Deve transformar diferentes Clients em DTOs distintos")
    void constructor_WithDifferentClients_CreatesDifferentDTOs() {
        Client client2 = new Client();
        client2.setId(UUID.randomUUID());
        client2.setName("Maria Santos");
        client2.setEmail("maria@email.com");
        client2.setPassword("OutraSenha@123");

        ClientDTO dto1 = new ClientDTO(client);
        ClientDTO dto2 = new ClientDTO(client2);

        assertThat(dto1.getId()).isNotEqualTo(dto2.getId());
        assertThat(dto1.getName()).isNotEqualTo(dto2.getName());
        assertThat(dto1.getEmail()).isNotEqualTo(dto2.getEmail());
    }

    @Test
    @DisplayName("Deve manter integridade dos dados após conversão")
    void constructor_PreservesDataIntegrity() {
        ClientDTO dto = new ClientDTO(client);

        assertThat(dto.getId()).isEqualTo(client.getId());
        assertThat(dto.getName()).isEqualTo(client.getName());
        assertThat(dto.getEmail()).isEqualTo(client.getEmail());
    }

    @Test
    @DisplayName("Deve permitir atualização de campos individuais")
    void setters_AllowIndividualFieldUpdates() {
        ClientDTO dto = new ClientDTO(client);
        UUID newId = UUID.randomUUID();

        dto.setId(newId);
        assertThat(dto.getId()).isEqualTo(newId);
        assertThat(dto.getName()).isEqualTo("João Silva");
        assertThat(dto.getEmail()).isEqualTo("joao@email.com");

        dto.setName("João Santos");
        assertThat(dto.getName()).isEqualTo("João Santos");

        dto.setEmail("novoemail@email.com");
        assertThat(dto.getEmail()).isEqualTo("novoemail@email.com");
    }

    @Test
    @DisplayName("Deve lidar com valores null nos campos")
    void constructor_WithNullFields_HandlesGracefully() {
        Client clientWithNulls = new Client();
        clientWithNulls.setId(clientId);

        ClientDTO dto = new ClientDTO(clientWithNulls);

        assertThat(dto.getId()).isEqualTo(clientId);
        assertThat(dto.getName()).isNull();
        assertThat(dto.getEmail()).isNull();
    }
}
