package com.nassau.gerenciador_de_renda.financeInfo.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nassau.gerenciador_de_renda.api.financeInfo.controller.FinanceInfoController;
import com.nassau.gerenciador_de_renda.api.financeInfo.dto.FinanceInfoDTO;
import com.nassau.gerenciador_de_renda.api.financeInfo.dto.FinanceInfoUpdateDTO;
import com.nassau.gerenciador_de_renda.api.financeInfo.model.FinanceInfo;
import com.nassau.gerenciador_de_renda.api.financeInfo.service.FinanceInfoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(FinanceInfoController.class)
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("FinanceInfo Controller Tests")
class FinanceInfoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private FinanceInfoService financeInfoService;

    private UUID clientId;
    private UUID financeInfoId;
    private FinanceInfoDTO financeInfoDTO;
    private FinanceInfo financeInfo;
    private FinanceInfoUpdateDTO updateDTO;

    @BeforeEach
    void setUp() {
        clientId = UUID.randomUUID();
        financeInfoId = UUID.randomUUID();

        financeInfoDTO = new FinanceInfoDTO();
        financeInfoDTO.setId(financeInfoId);
        financeInfoDTO.setIncome(new BigDecimal("5000.00"));
        financeInfoDTO.setProfission("Desenvolvedor");
        financeInfoDTO.setNetWorth(new BigDecimal("50000.00"));

        financeInfo = new FinanceInfo();
        financeInfo.setIncome(new BigDecimal("5000.00"));
        financeInfo.setProfission("Desenvolvedor");
        financeInfo.setNetWorth(new BigDecimal("50000.00"));

        updateDTO = new FinanceInfoUpdateDTO();
        updateDTO.setIncome(new BigDecimal("6000.00"));
        updateDTO.setProfission("Engenheiro");
        updateDTO.setNetWorth(new BigDecimal("60000.00"));
    }

    @Test
    @DisplayName("Deve retornar informações financeiras por ID do cliente")
    void shouldGetFinanceInfoByClientId() throws Exception {
        when(financeInfoService.getFinanceInfoByClientId(clientId)).thenReturn(financeInfoDTO);

        mockMvc.perform(get("/clients/{clientId}/finance-infos", clientId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(financeInfoId.toString()))
                .andExpect(jsonPath("$.income").value(5000.00))
                .andExpect(jsonPath("$.profission").value("Desenvolvedor"))
                .andExpect(jsonPath("$.netWorth").value(50000.00));

        verify(financeInfoService, times(1)).getFinanceInfoByClientId(clientId);
    }

    @Test
    @DisplayName("Deve criar novas informações financeiras")
    void shouldCreateFinanceInfo() throws Exception {
        when(financeInfoService.saveFinanceInfo(any(FinanceInfo.class))).thenReturn(financeInfoDTO);

        mockMvc.perform(post("/clients/{clientId}/finance-infos", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(financeInfo)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(financeInfoId.toString()))
                .andExpect(jsonPath("$.income").value(5000.00))
                .andExpect(jsonPath("$.profission").value("Desenvolvedor"))
                .andExpect(jsonPath("$.netWorth").value(50000.00));

        verify(financeInfoService, times(1)).saveFinanceInfo(any(FinanceInfo.class));
    }

    @Test
    @DisplayName("Deve retornar erro ao criar informações financeiras com dados inválidos")
    void shouldReturnBadRequestWhenCreatingWithInvalidData() throws Exception {
        FinanceInfo invalidFinanceInfo = new FinanceInfo();
        invalidFinanceInfo.setIncome(new BigDecimal("-100.00"));
        invalidFinanceInfo.setProfission("Ab");
        invalidFinanceInfo.setNetWorth(new BigDecimal("-1000.00"));

        mockMvc.perform(post("/clients/{clientId}/finance-infos", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidFinanceInfo)))
                .andExpect(status().isBadRequest());

        verify(financeInfoService, never()).saveFinanceInfo(any(FinanceInfo.class));
    }

    @Test
    @DisplayName("Deve atualizar informações financeiras")
    void shouldUpdateFinanceInfo() throws Exception {
        FinanceInfoDTO updatedDTO = new FinanceInfoDTO();
        updatedDTO.setId(financeInfoId);
        updatedDTO.setIncome(new BigDecimal("6000.00"));
        updatedDTO.setProfission("Engenheiro");
        updatedDTO.setNetWorth(new BigDecimal("60000.00"));

        when(financeInfoService.updateFinanceInfo(eq(financeInfoId), any(FinanceInfoUpdateDTO.class)))
                .thenReturn(updatedDTO);

        mockMvc.perform(patch("/clients/{clientId}/finance-infos/{id}", clientId, financeInfoId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.income").value(6000.00))
                .andExpect(jsonPath("$.profission").value("Engenheiro"))
                .andExpect(jsonPath("$.netWorth").value(60000.00));

        verify(financeInfoService, times(1)).updateFinanceInfo(eq(financeInfoId), any(FinanceInfoUpdateDTO.class));
    }

    @Test
    @DisplayName("Deve retornar erro ao atualizar com dados inválidos")
    void shouldReturnBadRequestWhenUpdatingWithInvalidData() throws Exception {
        FinanceInfoUpdateDTO invalidUpdateDTO = new FinanceInfoUpdateDTO();
        invalidUpdateDTO.setIncome(new BigDecimal("-500.00"));
        invalidUpdateDTO.setProfission("12");

        mockMvc.perform(patch("/clients/{clientId}/finance-infos/{id}", clientId, financeInfoId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidUpdateDTO)))
                .andExpect(status().isBadRequest());

        verify(financeInfoService, never()).updateFinanceInfo(any(UUID.class), any(FinanceInfoUpdateDTO.class));
    }

    @Test
    @DisplayName("Deve deletar informações financeiras")
    void shouldDeleteFinanceInfo() throws Exception {
        doNothing().when(financeInfoService).deleteFinanceInfo(financeInfoId);

        mockMvc.perform(delete("/clients/{clientId}/finance-infos/{id}", clientId, financeInfoId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        verify(financeInfoService, times(1)).deleteFinanceInfo(financeInfoId);
    }

    @Test
    @DisplayName("Deve retornar erro ao buscar informações financeiras inexistentes")
    void shouldReturnErrorWhenFinanceInfoNotFound() throws Exception {
        when(financeInfoService.getFinanceInfoByClientId(clientId))
                .thenThrow(new RuntimeException("Informações financeiras do cliente de id " + clientId + " não encontradas."));

        mockMvc.perform(get("/clients/{clientId}/finance-infos", clientId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isInternalServerError());

        verify(financeInfoService, times(1)).getFinanceInfoByClientId(clientId);
    }

    @Test
    @DisplayName("Deve validar renda mínima ao criar")
    void shouldValidateMinimumIncomeWhenCreating() throws Exception {
        FinanceInfo invalidFinanceInfo = new FinanceInfo();
        invalidFinanceInfo.setIncome(new BigDecimal("0.00"));
        invalidFinanceInfo.setProfission("Desenvolvedor");
        invalidFinanceInfo.setNetWorth(new BigDecimal("1000.00"));

        mockMvc.perform(post("/clients/{clientId}/finance-infos", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidFinanceInfo)))
                .andExpect(status().isBadRequest());

        verify(financeInfoService, never()).saveFinanceInfo(any(FinanceInfo.class));
    }

    @Test
    @DisplayName("Deve validar formato da profissão")
    void shouldValidateProfissionFormat() throws Exception {
        FinanceInfo invalidFinanceInfo = new FinanceInfo();
        invalidFinanceInfo.setIncome(new BigDecimal("5000.00"));
        invalidFinanceInfo.setProfission("Dev123");
        invalidFinanceInfo.setNetWorth(new BigDecimal("10000.00"));

        mockMvc.perform(post("/clients/{clientId}/finance-infos", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidFinanceInfo)))
                .andExpect(status().isBadRequest());

        verify(financeInfoService, never()).saveFinanceInfo(any(FinanceInfo.class));
    }
}
