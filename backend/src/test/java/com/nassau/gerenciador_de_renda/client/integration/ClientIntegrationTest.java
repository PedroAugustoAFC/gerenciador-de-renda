package com.nassau.gerenciador_de_renda.client.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nassau.gerenciador_de_renda.api.client.model.Client;
import com.nassau.gerenciador_de_renda.api.client.repository.ClientRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ClientIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ClientRepository clientRepository;

    @BeforeEach
    void setUp() {
        clientRepository.deleteAll();
    }

    @Test
    @DisplayName("Deve registrar, fazer login, buscar, atualizar e deletar cliente - Fluxo completo")
    void fullClientLifecycle_WorksCorrectly() throws Exception {
        // 1. Registrar cliente
        Client newClient = new Client();
        newClient.setName("João Silva");
        newClient.setEmail("joao@email.com");
        newClient.setPassword("Senha@123");

        String registerResponse = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newClient)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.name").value("João Silva"))
                .andExpect(jsonPath("$.email").value("joao@email.com"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> registerData = objectMapper.readValue(registerResponse, Map.class);
        String clientId = (String) registerData.get("id");

        // 2. Fazer login
        Map<String, String> loginRequest = new HashMap<>();
        loginRequest.put("email", "joao@email.com");
        loginRequest.put("password", "Senha@123");

        String loginResponse = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.clientId").value(clientId))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> loginData = objectMapper.readValue(loginResponse, Map.class);
        String token = (String) loginData.get("token");

        // 3. Buscar cliente por ID
        mockMvc.perform(get("/clients/{id}", clientId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(clientId))
                .andExpect(jsonPath("$.name").value("João Silva"))
                .andExpect(jsonPath("$.email").value("joao@email.com"));

        // 4. Atualizar cliente
        Map<String, String> updateRequest = new HashMap<>();
        updateRequest.put("name", "João Santos");

        mockMvc.perform(patch("/clients/{id}", clientId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("João Santos"));

        // 5. Deletar cliente
        mockMvc.perform(delete("/clients/{id}", clientId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("Não deve permitir registro com email duplicado")
    void register_WithDuplicateEmail_ReturnsConflict() throws Exception {
        Client client = new Client();
        client.setName("João Silva");
        client.setEmail("joao@email.com");
        client.setPassword("Senha@123");

        // Primeiro registro
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(client)))
                .andExpect(status().isOk());

        // Segundo registro com mesmo email
        Client duplicateClient = new Client();
        duplicateClient.setName("Maria Santos");
        duplicateClient.setEmail("joao@email.com");
        duplicateClient.setPassword("OutraSenha@123");

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicateClient)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Informação já cadastrada"))
                .andExpect(jsonPath("$.message").value("Email ja esta em uso"));
    }

    @Test
    @DisplayName("Deve validar credenciais no login")
    void login_WithInvalidCredentials_ReturnsUnauthorized() throws Exception {
        Client client = new Client();
        client.setName("João Silva");
        client.setEmail("joao@email.com");
        client.setPassword("Senha@123");

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(client)))
                .andExpect(status().isOk());

        Map<String, String> loginRequest = new HashMap<>();
        loginRequest.put("email", "joao@email.com");
        loginRequest.put("password", "SenhaErrada@123");

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Deve validar dados no registro")
    void register_WithInvalidData_ReturnsBadRequest() throws Exception {
        Client invalidClient = new Client();
        invalidClient.setName("Jo");
        invalidClient.setEmail("email-invalido");
        invalidClient.setPassword("123");

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidClient)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Deve atualizar email do cliente")
    void updateClient_WithNewEmail_UpdatesSuccessfully() throws Exception {
        // Registrar cliente
        Client client = new Client();
        client.setName("João Silva");
        client.setEmail("joao@email.com");
        client.setPassword("Senha@123");

        String registerResponse = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(client)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> data = objectMapper.readValue(registerResponse, Map.class);
        String clientId = (String) data.get("id");

        // Fazer login
        Map<String, String> loginRequest = new HashMap<>();
        loginRequest.put("email", "joao@email.com");
        loginRequest.put("password", "Senha@123");

        String loginResponse = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> loginData = objectMapper.readValue(loginResponse, Map.class);
        String token = (String) loginData.get("token");

        // Atualizar email
        Map<String, String> updateRequest = new HashMap<>();
        updateRequest.put("email", "novoemail@email.com");

        mockMvc.perform(patch("/clients/{id}", clientId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("novoemail@email.com"));
    }

    @Test
    @DisplayName("Deve atualizar senha do cliente")
    void updateClient_WithNewPassword_UpdatesSuccessfully() throws Exception {
        // Registrar cliente
        Client client = new Client();
        client.setName("João Silva");
        client.setEmail("joao@email.com");
        client.setPassword("Senha@123");

        String registerResponse = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(client)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> data = objectMapper.readValue(registerResponse, Map.class);
        String clientId = (String) data.get("id");

        // Login com senha antiga
        Map<String, String> loginRequest = new HashMap<>();
        loginRequest.put("email", "joao@email.com");
        loginRequest.put("password", "Senha@123");

        String loginResponse = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> loginData = objectMapper.readValue(loginResponse, Map.class);
        String token = (String) loginData.get("token");

        // Atualizar senha
        Map<String, String> updateRequest = new HashMap<>();
        updateRequest.put("password", "NovaSenha@123");

        mockMvc.perform(patch("/clients/{id}", clientId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk());

        // Fazer login com nova senha
        Map<String, String> newLoginRequest = new HashMap<>();
        newLoginRequest.put("email", "joao@email.com");
        newLoginRequest.put("password", "NovaSenha@123");

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newLoginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists());
    }

    @Test
    @DisplayName("Não deve permitir atualização com dados duplicados")
    void updateClient_WithDuplicateData_ReturnsConflict() throws Exception {
        // Registrar primeiro cliente
        Client client1 = new Client();
        client1.setName("João Silva");
        client1.setEmail("joao@email.com");
        client1.setPassword("Senha@123");

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(client1)))
                .andExpect(status().isOk());

        // Registrar segundo cliente
        Client client2 = new Client();
        client2.setName("Maria Santos");
        client2.setEmail("maria@email.com");
        client2.setPassword("Maria@123");

        String registerResponse = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(client2)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> data = objectMapper.readValue(registerResponse, Map.class);
        String clientId = (String) data.get("id");

        // Login segundo cliente
        Map<String, String> loginRequest = new HashMap<>();
        loginRequest.put("email", "maria@email.com");
        loginRequest.put("password", "Maria@123");

        String loginResponse = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> loginData = objectMapper.readValue(loginResponse, Map.class);
        String token = (String) loginData.get("token");

        // Tentar atualizar para email já existente
        Map<String, String> updateRequest = new HashMap<>();
        updateRequest.put("email", "joao@email.com");

        mockMvc.perform(patch("/clients/{id}", clientId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Informação já cadastrada"));
    }
}

