package com.nassau.gerenciador_de_renda.client.service;

import com.nassau.gerenciador_de_renda.api.client.model.Client;
import com.nassau.gerenciador_de_renda.api.client.repository.ClientRepository;
import com.nassau.gerenciador_de_renda.api.client.service.ClientDetailsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Testes do ClientDetailsService")
class ClientDetailsServiceTest {

    @Mock
    private ClientRepository clientRepository;

    @InjectMocks
    private ClientDetailsService clientDetailsService;

    private Client client;
    private UUID clientId;

    @BeforeEach
    void setUp() {
        clientId = UUID.randomUUID();

        client = new Client();
        client.setId(clientId);
        client.setName("João Silva");
        client.setEmail("joao@email.com");
        client.setPassword("senhaEncriptada");
    }

    @Test
    @DisplayName("Deve carregar usuário por email com sucesso")
    void loadUserByUsername_WithValidEmail_ReturnsUserDetails() {
        when(clientRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(client));

        UserDetails userDetails = clientDetailsService.loadUserByUsername("joao@email.com");

        assertNotNull(userDetails);
        assertEquals("joao@email.com", userDetails.getUsername());
        assertEquals("senhaEncriptada", userDetails.getPassword());
        assertTrue(userDetails.getAuthorities().stream()
                .anyMatch(auth -> auth.getAuthority().equals("ROLE_USER")));

        verify(clientRepository, times(1)).findByEmail("joao@email.com");
    }

    @Test
    @DisplayName("Deve lançar UsernameNotFoundException quando usuário não existe")
    void loadUserByUsername_WithNonExistentEmail_ThrowsException() {
        when(clientRepository.findByEmail("inexistente@email.com"))
                .thenReturn(Optional.empty());

        UsernameNotFoundException exception = assertThrows(
                UsernameNotFoundException.class,
                () -> clientDetailsService.loadUserByUsername("inexistente@email.com")
        );

        assertThat(exception.getMessage()).contains("não encontrado");
        verify(clientRepository, times(1)).findByEmail("inexistente@email.com");
    }

    @Test
    @DisplayName("Deve retornar UserDetails com senha correta")
    void loadUserByUsername_ReturnsUserDetailsWithCorrectPassword() {
        when(clientRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(client));

        UserDetails userDetails = clientDetailsService.loadUserByUsername("joao@email.com");

        assertEquals(client.getPassword(), userDetails.getPassword());
    }

    @Test
    @DisplayName("Deve retornar UserDetails com role USER")
    void loadUserByUsername_ReturnsUserDetailsWithUserRole() {
        when(clientRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(client));

        UserDetails userDetails = clientDetailsService.loadUserByUsername("joao@email.com");

        assertThat(userDetails.getAuthorities()).hasSize(1);
        assertThat(userDetails.getAuthorities())
                .extracting("authority")
                .contains("ROLE_USER");
    }

    @Test
    @DisplayName("Deve retornar conta ativa por padrão")
    void loadUserByUsername_ReturnsEnabledAccount() {
        when(clientRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(client));

        UserDetails userDetails = clientDetailsService.loadUserByUsername("joao@email.com");

        assertTrue(userDetails.isEnabled());
        assertTrue(userDetails.isAccountNonExpired());
        assertTrue(userDetails.isAccountNonLocked());
        assertTrue(userDetails.isCredentialsNonExpired());
    }

    @Test
    @DisplayName("Deve usar email como username")
    void loadUserByUsername_UsesEmailAsUsername() {
        when(clientRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(client));

        UserDetails userDetails = clientDetailsService.loadUserByUsername("joao@email.com");

        assertEquals(client.getEmail(), userDetails.getUsername());
    }

    @Test
    @DisplayName("Deve buscar múltiplos usuários diferentes")
    void loadUserByUsername_WithDifferentEmails_LoadsDifferentUsers() {
        Client client2 = new Client();
        client2.setId(UUID.randomUUID());
        client2.setName("Maria Santos");
        client2.setEmail("maria@email.com");
        client2.setPassword("outraSenhaEncriptada");

        when(clientRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(client));
        when(clientRepository.findByEmail("maria@email.com")).thenReturn(Optional.of(client2));

        UserDetails userDetails1 = clientDetailsService.loadUserByUsername("joao@email.com");
        UserDetails userDetails2 = clientDetailsService.loadUserByUsername("maria@email.com");

        assertNotEquals(userDetails1.getUsername(), userDetails2.getUsername());
        assertNotEquals(userDetails1.getPassword(), userDetails2.getPassword());
    }

    @Test
    @DisplayName("Deve lidar com emails em diferentes casos")
    void loadUserByUsername_WithDifferentEmailCases_WorksCorrectly() {
        when(clientRepository.findByEmail("JOAO@EMAIL.COM")).thenReturn(Optional.of(client));

        UserDetails userDetails = clientDetailsService.loadUserByUsername("JOAO@EMAIL.COM");

        assertNotNull(userDetails);
        verify(clientRepository, times(1)).findByEmail("JOAO@EMAIL.COM");
    }

    @Test
    @DisplayName("Deve lançar exceção com mensagem apropriada")
    void loadUserByUsername_WhenNotFound_ThrowsExceptionWithMessage() {
        String email = "naoexiste@email.com";
        when(clientRepository.findByEmail(email)).thenReturn(Optional.empty());

        UsernameNotFoundException exception = assertThrows(
                UsernameNotFoundException.class,
                () -> clientDetailsService.loadUserByUsername(email)
        );

        assertNotNull(exception.getMessage());
        assertFalse(exception.getMessage().isEmpty());
    }

    @Test
    @DisplayName("Deve invocar repositório exatamente uma vez")
    void loadUserByUsername_InvokesRepositoryOnce() {
        when(clientRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(client));

        clientDetailsService.loadUserByUsername("joao@email.com");

        verify(clientRepository, times(1)).findByEmail("joao@email.com");
        verifyNoMoreInteractions(clientRepository);
    }
}
