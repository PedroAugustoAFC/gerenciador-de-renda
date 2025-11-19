package com.nassau.gerenciador_de_renda.client.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nassau.gerenciador_de_renda.api.client.controller.AuthController;
import com.nassau.gerenciador_de_renda.api.client.dto.ClientDTO;
import com.nassau.gerenciador_de_renda.api.client.model.Client;
import com.nassau.gerenciador_de_renda.api.client.service.ClientService;
import com.nassau.gerenciador_de_renda.api.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ClientService clientService;

    @MockBean
    private PasswordEncoder passwordEncoder;

    private Client client;
    private ClientDTO clientDTO;

    @BeforeEach
    void setUp() {
        UUID clientId = UUID.randomUUID();

        client = new Client();
        client.setId(clientId);
        client.setName("João Silva");
        client.setEmail("joao@email.com");
        client.setPassword("encodedPassword");

        clientDTO = new ClientDTO();
        clientDTO.setId(clientId);
        clientDTO.setName("João Silva");
        clientDTO.setEmail("joao@email.com");
    }

    @Test
    @DisplayName("POST /auth/register - Deve registrar cliente com sucesso")
    void register_WithValidData_ReturnsClientDTO() throws Exception {
        when(clientService.createClient(any(Client.class))).thenReturn(clientDTO);

        Client newClient = new Client();
        newClient.setName("João Silva");
        newClient.setEmail("joao@email.com");
        newClient.setPassword("Senha@123");

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newClient)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.name").value("João Silva"))
                .andExpect(jsonPath("$.email").value("joao@email.com"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    @DisplayName("POST /auth/register - Deve retornar erro 400 com nome inválido")
    void register_WithInvalidName_ReturnsBadRequest() throws Exception {
        Client invalidClient = new Client();
        invalidClient.setName("Jo");
        invalidClient.setEmail("joao@email.com");
        invalidClient.setPassword("Senha@123");

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidClient)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /auth/register - Deve retornar erro 400 com email inválido")
    void register_WithInvalidEmail_ReturnsBadRequest() throws Exception {
        Client invalidClient = new Client();
        invalidClient.setName("João Silva");
        invalidClient.setEmail("email-invalido");
        invalidClient.setPassword("Senha@123");

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidClient)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /auth/register - Deve retornar erro 400 com senha fraca")
    void register_WithWeakPassword_ReturnsBadRequest() throws Exception {
        Client invalidClient = new Client();
        invalidClient.setName("João Silva");
        invalidClient.setEmail("joao@email.com");
        invalidClient.setPassword("senha123");

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidClient)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /auth/login - Deve fazer login com sucesso")
    void login_WithValidCredentials_ReturnsToken() throws Exception {
        when(clientService.getClientByEmail("joao@email.com")).thenReturn(client);
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(true);

        Map<String, String> loginRequest = new HashMap<>();
        loginRequest.put("email", "joao@email.com");
        loginRequest.put("password", "Senha@123");

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.clientId").exists());
    }

    @Test
    @DisplayName("POST /auth/login - Deve retornar 401 com credenciais inválidas")
    void login_WithInvalidPassword_ReturnsUnauthorized() throws Exception {
        when(clientService.getClientByEmail("joao@email.com")).thenReturn(client);
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(false);

        Map<String, String> loginRequest = new HashMap<>();
        loginRequest.put("email", "joao@email.com");
        loginRequest.put("password", "SenhaErrada@123");

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("POST /auth/login - Deve retornar 401 quando cliente não existe")
    void login_WithNonExistentEmail_ReturnsUnauthorized() throws Exception {
        when(clientService.getClientByEmail(anyString())).thenReturn(null);

        Map<String, String> loginRequest = new HashMap<>();
        loginRequest.put("email", "inexistente@email.com");
        loginRequest.put("password", "Senha@123");

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isUnauthorized());
    }
}


