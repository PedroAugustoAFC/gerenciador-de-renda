package com.nassau.gerenciador_de_renda.client.service;

import com.nassau.gerenciador_de_renda.api.client.dto.ClientDTO;
import com.nassau.gerenciador_de_renda.api.client.dto.ClientUpdateDTO;
import com.nassau.gerenciador_de_renda.api.client.model.Client;
import com.nassau.gerenciador_de_renda.api.client.repository.ClientRepository;
import com.nassau.gerenciador_de_renda.api.client.service.ClientService;
import com.nassau.gerenciador_de_renda.api.exceptions.ResourceAlreadyRegisteredException;
import com.nassau.gerenciador_de_renda.api.exceptions.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClientServiceTest {

    @Mock
    private ClientRepository clientRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private ClientService clientService;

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
    @DisplayName("Deve retornar ClientDTO quando buscar por ID existente")
    void getClientById_WithValidId_ReturnsClientDTO() {
        when(clientRepository.findById(clientId)).thenReturn(Optional.of(client));

        ClientDTO result = clientService.getClientById(clientId);

        assertNotNull(result);
        assertEquals(clientId, result.getId());
        assertEquals("João Silva", result.getName());
        assertEquals("joao@email.com", result.getEmail());
        verify(clientRepository, times(1)).findById(clientId);
    }

    @Test
    @DisplayName("Deve lançar ResourceNotFoundException quando ID não existe")
    void getClientById_WithInvalidId_ThrowsException() {
        when(clientRepository.findById(clientId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> clientService.getClientById(clientId));
        verify(clientRepository, times(1)).findById(clientId);
    }

    @Test
    @DisplayName("Deve retornar Client quando buscar por email existente")
    void getClientByEmail_WithValidEmail_ReturnsClient() {
        when(clientRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(client));

        Client result = clientService.getClientByEmail("joao@email.com");

        assertNotNull(result);
        assertEquals("joao@email.com", result.getEmail());
        verify(clientRepository, times(1)).findByEmail("joao@email.com");
    }

    @Test
    @DisplayName("Deve lançar ResourceNotFoundException quando email não existe")
    void getClientByEmail_WithInvalidEmail_ThrowsException() {
        when(clientRepository.findByEmail(anyString())).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> clientService.getClientByEmail("inexistente@email.com"));
    }

    @Test
    @DisplayName("Deve criar cliente com sucesso")
    void createClient_WithValidData_ReturnsClientDTO() {
        when(clientRepository.existsByEmail(client.getEmail())).thenReturn(false);
        when(passwordEncoder.encode(client.getPassword())).thenReturn("encodedPassword");
        when(clientRepository.save(any(Client.class))).thenReturn(client);

        ClientDTO result = clientService.createClient(client);

        assertNotNull(result);
        assertEquals(client.getName(), result.getName());
        assertEquals(client.getEmail(), result.getEmail());
        verify(clientRepository, times(1)).existsByEmail(client.getEmail());
        verify(passwordEncoder, times(1)).encode("Senha@123");
        verify(clientRepository, times(1)).save(any(Client.class));
    }

    @Test
    @DisplayName("Deve lançar exceção quando email já existe")
    void createClient_WithExistingEmail_ThrowsException() {
        when(clientRepository.existsByEmail(client.getEmail())).thenReturn(true);

        assertThrows(ResourceAlreadyRegisteredException.class,
                () -> clientService.createClient(client));
        verify(clientRepository, times(1)).existsByEmail(client.getEmail());
        verify(clientRepository, never()).save(any(Client.class));
    }

    @Test
    @DisplayName("Deve atualizar nome do cliente")
    void updateClient_WithNewName_ReturnsUpdatedClientDTO() {
        ClientUpdateDTO updateDTO = new ClientUpdateDTO();
        updateDTO.setName("João Santos");

        when(clientRepository.findById(clientId)).thenReturn(Optional.of(client));
        when(clientRepository.save(any(Client.class))).thenReturn(client);

        ClientDTO result = clientService.updateClient(clientId, updateDTO);

        assertNotNull(result);
        verify(clientRepository, times(1)).findById(clientId);
        verify(clientRepository, times(1)).save(any(Client.class));
    }

    @Test
    @DisplayName("Deve lançar exceção quando nome é igual ao anterior")
    void updateClient_WithSameName_ThrowsException() {
        ClientUpdateDTO updateDTO = new ClientUpdateDTO();
        updateDTO.setName("João Silva");

        when(clientRepository.findById(clientId)).thenReturn(Optional.of(client));

        assertThrows(ResourceAlreadyRegisteredException.class,
                () -> clientService.updateClient(clientId, updateDTO));
    }

    @Test
    @DisplayName("Deve atualizar email do cliente")
    void updateClient_WithNewEmail_ReturnsUpdatedClientDTO() {
        ClientUpdateDTO updateDTO = new ClientUpdateDTO();
        updateDTO.setEmail("novoemail@email.com");

        when(clientRepository.findById(clientId)).thenReturn(Optional.of(client));
        when(clientRepository.existsByEmail("novoemail@email.com")).thenReturn(false);
        when(clientRepository.save(any(Client.class))).thenReturn(client);

        ClientDTO result = clientService.updateClient(clientId, updateDTO);

        assertNotNull(result);
        verify(clientRepository, times(1)).existsByEmail("novoemail@email.com");
    }

    @Test
    @DisplayName("Deve lançar exceção quando email já está em uso")
    void updateClient_WithExistingEmail_ThrowsException() {
        ClientUpdateDTO updateDTO = new ClientUpdateDTO();
        updateDTO.setEmail("outro@email.com");

        when(clientRepository.findById(clientId)).thenReturn(Optional.of(client));
        when(clientRepository.existsByEmail("outro@email.com")).thenReturn(true);

        assertThrows(ResourceAlreadyRegisteredException.class,
                () -> clientService.updateClient(clientId, updateDTO));
    }

    @Test
    @DisplayName("Deve atualizar senha do cliente")
    void updateClient_WithNewPassword_ReturnsUpdatedClientDTO() {
        ClientUpdateDTO updateDTO = new ClientUpdateDTO();
        updateDTO.setPassword("NovaSenha@123");

        when(clientRepository.findById(clientId)).thenReturn(Optional.of(client));
        when(passwordEncoder.matches("NovaSenha@123", "Senha@123")).thenReturn(false);
        when(passwordEncoder.encode("NovaSenha@123")).thenReturn("newEncodedPassword");
        when(clientRepository.save(any(Client.class))).thenReturn(client);

        ClientDTO result = clientService.updateClient(clientId, updateDTO);

        assertNotNull(result);
        verify(passwordEncoder, times(1)).matches("NovaSenha@123", "Senha@123");
        verify(passwordEncoder, times(1)).encode("NovaSenha@123");
    }

    @Test
    @DisplayName("Deve lançar exceção quando senha é igual à anterior")
    void updateClient_WithSamePassword_ThrowsException() {
        ClientUpdateDTO updateDTO = new ClientUpdateDTO();
        updateDTO.setPassword("Senha@123");

        when(clientRepository.findById(clientId)).thenReturn(Optional.of(client));
        when(passwordEncoder.matches("Senha@123", client.getPassword())).thenReturn(true);

        assertThrows(ResourceAlreadyRegisteredException.class,
                () -> clientService.updateClient(clientId, updateDTO));
    }

    @Test
    @DisplayName("Deve deletar cliente existente")
    void deleteClient_WithValidId_DeletesSuccessfully() {
        when(clientRepository.existsById(clientId)).thenReturn(true);
        doNothing().when(clientRepository).deleteById(clientId);

        assertDoesNotThrow(() -> clientService.deleteClient(clientId));

        verify(clientRepository, times(1)).existsById(clientId);
        verify(clientRepository, times(1)).deleteById(clientId);
    }

    @Test
    @DisplayName("Deve lançar exceção ao deletar cliente inexistente")
    void deleteClient_WithInvalidId_ThrowsException() {
        when(clientRepository.existsById(clientId)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class,
                () -> clientService.deleteClient(clientId));
        verify(clientRepository, times(1)).existsById(clientId);
        verify(clientRepository, never()).deleteById(any());
    }
}
