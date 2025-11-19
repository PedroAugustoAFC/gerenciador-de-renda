package com.nassau.gerenciador_de_renda.client.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nassau.gerenciador_de_renda.api.client.controller.ClientController;
import com.nassau.gerenciador_de_renda.api.client.dto.ClientDTO;
import com.nassau.gerenciador_de_renda.api.client.dto.ClientUpdateDTO;
import com.nassau.gerenciador_de_renda.api.client.service.ClientService;
import com.nassau.gerenciador_de_renda.api.security.ValidateAccessService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ClientController.class)
@AutoConfigureMockMvc(addFilters = false)
class ClientControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ClientService clientService;

    @MockBean
    private ValidateAccessService validateAccessService;

    private ClientDTO clientDTO;
    private UUID clientId;

    @BeforeEach
    void setUp() {
        clientId = UUID.randomUUID();

        clientDTO = new ClientDTO();
        clientDTO.setId(clientId);
        clientDTO.setName("João Silva");
        clientDTO.setEmail("joao@email.com");
    }

    @Test
    @DisplayName("GET /clients/{id} - Deve retornar cliente por ID")
    void getClientById_WithValidId_ReturnsClient() throws Exception {
        doNothing().when(validateAccessService).validateClientAccess(any(UUID.class), any());
        when(clientService.getClientById(clientId)).thenReturn(clientDTO);

        mockMvc.perform(get("/clients/{id}", clientId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(clientId.toString()))
                .andExpect(jsonPath("$.name").value("João Silva"))
                .andExpect(jsonPath("$.email").value("joao@email.com"));

        verify(validateAccessService, times(1)).validateClientAccess(eq(clientId), any());
        verify(clientService, times(1)).getClientById(clientId);
    }

    @Test
    @DisplayName("PATCH /clients/{id} - Deve atualizar cliente com sucesso")
    void updateClient_WithValidData_ReturnsUpdatedClient() throws Exception {
        ClientUpdateDTO updateDTO = new ClientUpdateDTO();
        updateDTO.setName("João Santos");

        ClientDTO updatedClientDTO = new ClientDTO();
        updatedClientDTO.setId(clientId);
        updatedClientDTO.setName("João Santos");
        updatedClientDTO.setEmail("joao@email.com");

        doNothing().when(validateAccessService).validateClientAccess(any(UUID.class), any());
        when(clientService.updateClient(eq(clientId), any(ClientUpdateDTO.class)))
                .thenReturn(updatedClientDTO);

        mockMvc.perform(patch("/clients/{id}", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(clientId.toString()))
                .andExpect(jsonPath("$.name").value("João Santos"))
                .andExpect(jsonPath("$.email").value("joao@email.com"));

        verify(validateAccessService, times(1)).validateClientAccess(eq(clientId), any());
        verify(clientService, times(1)).updateClient(eq(clientId), any(ClientUpdateDTO.class));
    }

    @Test
    @DisplayName("PATCH /clients/{id} - Deve retornar erro 400 com dados inválidos")
    void updateClient_WithInvalidData_ReturnsBadRequest() throws Exception {
        ClientUpdateDTO invalidUpdateDTO = new ClientUpdateDTO();
        invalidUpdateDTO.setName("Jo");
        invalidUpdateDTO.setEmail("email-invalido");

        doNothing().when(validateAccessService).validateClientAccess(any(UUID.class), any());

        mockMvc.perform(patch("/clients/{id}", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidUpdateDTO)))
                .andExpect(status().isBadRequest());

        verify(clientService, never()).updateClient(any(), any());
    }

    @Test
    @DisplayName("PATCH /clients/{id} - Deve atualizar apenas email")
    void updateClient_WithOnlyEmail_UpdatesEmail() throws Exception {
        ClientUpdateDTO updateDTO = new ClientUpdateDTO();
        updateDTO.setEmail("novoemail@email.com");

        ClientDTO updatedClientDTO = new ClientDTO();
        updatedClientDTO.setId(clientId);
        updatedClientDTO.setName("João Silva");
        updatedClientDTO.setEmail("novoemail@email.com");

        doNothing().when(validateAccessService).validateClientAccess(any(UUID.class), any());
        when(clientService.updateClient(eq(clientId), any(ClientUpdateDTO.class)))
                .thenReturn(updatedClientDTO);

        mockMvc.perform(patch("/clients/{id}", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("novoemail@email.com"));
    }

    @Test
    @DisplayName("PATCH /clients/{id} - Deve atualizar apenas senha")
    void updateClient_WithOnlyPassword_UpdatesPassword() throws Exception {
        ClientUpdateDTO updateDTO = new ClientUpdateDTO();
        updateDTO.setPassword("NovaSenha@123");

        ClientDTO updatedClientDTO = new ClientDTO();
        updatedClientDTO.setId(clientId);
        updatedClientDTO.setName("João Silva");
        updatedClientDTO.setEmail("joao@email.com");

        doNothing().when(validateAccessService).validateClientAccess(any(UUID.class), any());
        when(clientService.updateClient(eq(clientId), any(ClientUpdateDTO.class)))
                .thenReturn(updatedClientDTO);

        mockMvc.perform(patch("/clients/{id}", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDTO)))
                .andExpect(status().isOk());

        verify(clientService, times(1)).updateClient(eq(clientId), any(ClientUpdateDTO.class));
    }

    @Test
    @DisplayName("DELETE /clients/{id} - Deve deletar cliente com sucesso")
    void deleteClient_WithValidId_ReturnsNoContent() throws Exception {
        doNothing().when(validateAccessService).validateClientAccess(any(UUID.class), any());
        doNothing().when(clientService).deleteClient(clientId);

        mockMvc.perform(delete("/clients/{id}", clientId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());

        verify(validateAccessService, times(1)).validateClientAccess(eq(clientId), any());
        verify(clientService, times(1)).deleteClient(clientId);
    }

    @Test
    @DisplayName("GET /clients/{id} - Deve validar acesso do cliente")
    void getClientById_ValidatesClientAccess() throws Exception {
        doNothing().when(validateAccessService).validateClientAccess(any(UUID.class), any());
        when(clientService.getClientById(clientId)).thenReturn(clientDTO);

        mockMvc.perform(get("/clients/{id}", clientId))
                .andExpect(status().isOk());

        verify(validateAccessService, times(1)).validateClientAccess(eq(clientId), any());
    }

    @Test
    @DisplayName("PATCH /clients/{id} - Deve validar acesso antes de atualizar")
    void updateClient_ValidatesClientAccess() throws Exception {
        ClientUpdateDTO updateDTO = new ClientUpdateDTO();
        updateDTO.setName("Novo Nome");

        doNothing().when(validateAccessService).validateClientAccess(any(UUID.class), any());
        when(clientService.updateClient(any(), any())).thenReturn(clientDTO);

        mockMvc.perform(patch("/clients/{id}", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDTO)))
                .andExpect(status().isOk());

        verify(validateAccessService, times(1)).validateClientAccess(eq(clientId), any());
    }

    @Test
    @DisplayName("DELETE /clients/{id} - Deve validar acesso antes de deletar")
    void deleteClient_ValidatesClientAccess() throws Exception {
        doNothing().when(validateAccessService).validateClientAccess(any(UUID.class), any());
        doNothing().when(clientService).deleteClient(clientId);

        mockMvc.perform(delete("/clients/{id}", clientId))
                .andExpect(status().isNoContent());

        verify(validateAccessService, times(1)).validateClientAccess(eq(clientId), any());
    }
}