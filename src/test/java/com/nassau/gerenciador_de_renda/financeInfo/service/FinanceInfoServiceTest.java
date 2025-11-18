package com.nassau.gerenciador_de_renda.financeInfo.service;

import com.nassau.gerenciador_de_renda.api.exceptions.ResourceAlreadyRegisteredException;
import com.nassau.gerenciador_de_renda.api.financeInfo.dto.FinanceInfoDTO;
import com.nassau.gerenciador_de_renda.api.financeInfo.dto.FinanceInfoUpdateDTO;
import com.nassau.gerenciador_de_renda.api.financeInfo.model.FinanceInfo;
import com.nassau.gerenciador_de_renda.api.financeInfo.repository.FinanceInfoRepository;
import com.nassau.gerenciador_de_renda.api.financeInfo.service.FinanceInfoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("FinanceInfo Service Tests")
class FinanceInfoServiceTest {

    @Mock
    private FinanceInfoRepository financeInfoRepository;

    @InjectMocks
    private FinanceInfoService financeInfoService;

    private UUID clientId;
    private UUID financeInfoId;
    private FinanceInfo financeInfo;
    private FinanceInfoUpdateDTO updateDTO;

    @BeforeEach
    void setUp() {
        clientId = UUID.randomUUID();
        financeInfoId = UUID.randomUUID();

        financeInfo = new FinanceInfo();
        financeInfo.setId(financeInfoId);
        financeInfo.setClientId(clientId);
        financeInfo.setIncome(new BigDecimal("5000.00"));
        financeInfo.setProfission("Desenvolvedor");
        financeInfo.setNetWorth(new BigDecimal("50000.00"));

        updateDTO = new FinanceInfoUpdateDTO();
    }

    @Test
    @DisplayName("Deve retornar patrimônio líquido por ID do cliente")
    void shouldGetNetWorthByClientId() {
        when(financeInfoRepository.findByClientId(clientId)).thenReturn(Optional.of(financeInfo));

        Optional<BigDecimal> netWorth = financeInfoService.getNetWorth(clientId);

        assertTrue(netWorth.isPresent());
        assertEquals(new BigDecimal("50000.00"), netWorth.get());
        verify(financeInfoRepository, times(1)).findByClientId(clientId);
    }

    @Test
    @DisplayName("Deve retornar vazio quando cliente não possui informações financeiras")
    void shouldReturnEmptyWhenClientHasNoFinanceInfo() {
        when(financeInfoRepository.findByClientId(clientId)).thenReturn(Optional.empty());

        Optional<BigDecimal> netWorth = financeInfoService.getNetWorth(clientId);

        assertFalse(netWorth.isPresent());
        verify(financeInfoRepository, times(1)).findByClientId(clientId);
    }

    @Test
    @DisplayName("Deve retornar informações financeiras por ID do cliente")
    void shouldGetFinanceInfoByClientId() {
        when(financeInfoRepository.findByClientId(clientId)).thenReturn(Optional.of(financeInfo));

        FinanceInfoDTO result = financeInfoService.getFinanceInfoByClientId(clientId);

        assertNotNull(result);
        assertEquals(financeInfoId, result.getId());
        assertEquals(new BigDecimal("5000.00"), result.getIncome());
        assertEquals("Desenvolvedor", result.getProfission());
        assertEquals(new BigDecimal("50000.00"), result.getNetWorth());
        verify(financeInfoRepository, times(1)).findByClientId(clientId);
    }

    @Test
    @DisplayName("Deve lançar exceção quando informações financeiras não são encontradas")
    void shouldThrowExceptionWhenFinanceInfoNotFound() {
        when(financeInfoRepository.findByClientId(clientId)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            financeInfoService.getFinanceInfoByClientId(clientId);
        });

        assertTrue(exception.getMessage().contains("não encontradas"));
        verify(financeInfoRepository, times(1)).findByClientId(clientId);
    }

    @Test
    @DisplayName("Deve salvar informações financeiras")
    void shouldSaveFinanceInfo() {
        when(financeInfoRepository.save(any(FinanceInfo.class))).thenReturn(financeInfo);

        FinanceInfoDTO result = financeInfoService.saveFinanceInfo(financeInfo);

        assertNotNull(result);
        assertEquals(financeInfoId, result.getId());
        assertEquals(new BigDecimal("5000.00"), result.getIncome());
        verify(financeInfoRepository, times(1)).save(financeInfo);
    }

    @Test
    @DisplayName("Deve atualizar renda com sucesso")
    void shouldUpdateIncome() {
        updateDTO.setIncome(new BigDecimal("6000.00"));
        when(financeInfoRepository.findByClientId(clientId)).thenReturn(Optional.of(financeInfo));
        when(financeInfoRepository.save(any(FinanceInfo.class))).thenReturn(financeInfo);

        FinanceInfoDTO result = financeInfoService.updateFinanceInfo(clientId, updateDTO);

        assertNotNull(result);
        verify(financeInfoRepository, times(1)).findByClientId(clientId);
        verify(financeInfoRepository, times(1)).save(any(FinanceInfo.class));
    }

    @Test
    @DisplayName("Deve lançar exceção ao tentar atualizar renda com valor igual ao anterior")
    void shouldThrowExceptionWhenUpdatingIncomeWithSameValue() {
        updateDTO.setIncome(new BigDecimal("5000.00"));
        when(financeInfoRepository.findByClientId(clientId)).thenReturn(Optional.of(financeInfo));

        ResourceAlreadyRegisteredException exception = assertThrows(
                ResourceAlreadyRegisteredException.class,
                () -> financeInfoService.updateFinanceInfo(clientId, updateDTO)
        );

        assertTrue(exception.getMessage().contains("Rendimento igual ao anterior"));
        verify(financeInfoRepository, times(1)).findByClientId(clientId);
        verify(financeInfoRepository, never()).save(any(FinanceInfo.class));
    }

    @Test
    @DisplayName("Deve atualizar profissão com sucesso")
    void shouldUpdateProfission() {
        updateDTO.setProfission("Engenheiro");
        when(financeInfoRepository.findByClientId(clientId)).thenReturn(Optional.of(financeInfo));
        when(financeInfoRepository.save(any(FinanceInfo.class))).thenReturn(financeInfo);

        FinanceInfoDTO result = financeInfoService.updateFinanceInfo(clientId, updateDTO);

        assertNotNull(result);
        verify(financeInfoRepository, times(1)).findByClientId(clientId);
        verify(financeInfoRepository, times(1)).save(any(FinanceInfo.class));
    }

    @Test
    @DisplayName("Deve lançar exceção ao tentar atualizar profissão com valor igual ao anterior")
    void shouldThrowExceptionWhenUpdatingProfissionWithSameValue() {
        updateDTO.setProfission("Desenvolvedor");
        when(financeInfoRepository.findByClientId(clientId)).thenReturn(Optional.of(financeInfo));

        ResourceAlreadyRegisteredException exception = assertThrows(
                ResourceAlreadyRegisteredException.class,
                () -> financeInfoService.updateFinanceInfo(clientId, updateDTO)
        );

        assertTrue(exception.getMessage().contains("Profissão igual a anterior"));
        verify(financeInfoRepository, times(1)).findByClientId(clientId);
        verify(financeInfoRepository, never()).save(any(FinanceInfo.class));
    }

    @Test
    @DisplayName("Deve atualizar patrimônio líquido com sucesso")
    void shouldUpdateNetWorth() {
        updateDTO.setNetWorth(new BigDecimal("60000.00"));
        when(financeInfoRepository.findByClientId(clientId)).thenReturn(Optional.of(financeInfo));
        when(financeInfoRepository.save(any(FinanceInfo.class))).thenReturn(financeInfo);

        FinanceInfoDTO result = financeInfoService.updateFinanceInfo(clientId, updateDTO);

        assertNotNull(result);
        verify(financeInfoRepository, times(1)).findByClientId(clientId);
        verify(financeInfoRepository, times(1)).save(any(FinanceInfo.class));
    }

    @Test
    @DisplayName("Deve lançar exceção ao tentar atualizar patrimônio líquido com valor igual ao anterior")
    void shouldThrowExceptionWhenUpdatingNetWorthWithSameValue() {
        updateDTO.setNetWorth(new BigDecimal("50000.00"));
        when(financeInfoRepository.findByClientId(clientId)).thenReturn(Optional.of(financeInfo));

        ResourceAlreadyRegisteredException exception = assertThrows(
                ResourceAlreadyRegisteredException.class,
                () -> financeInfoService.updateFinanceInfo(clientId, updateDTO)
        );

        assertTrue(exception.getMessage().contains("Patrimônio líquido igual ao anterior"));
        verify(financeInfoRepository, times(1)).findByClientId(clientId);
        verify(financeInfoRepository, never()).save(any(FinanceInfo.class));
    }

    @Test
    @DisplayName("Deve atualizar patrimônio líquido após despesa")
    void shouldUpdateNetWorthAfterExpense() {
        BigDecimal expenseValue = new BigDecimal("10000.00");
        BigDecimal expectedNetWorth = new BigDecimal("40000.00");

        when(financeInfoRepository.findByClientId(clientId)).thenReturn(Optional.of(financeInfo));
        when(financeInfoRepository.save(any(FinanceInfo.class))).thenAnswer(invocation -> {
            FinanceInfo saved = invocation.getArgument(0);
            assertEquals(expectedNetWorth, saved.getNetWorth());
            return saved;
        });

        FinanceInfoDTO result = financeInfoService.updateNetWorthAfterExpense(clientId, expenseValue);

        assertNotNull(result);
        verify(financeInfoRepository, times(1)).findByClientId(clientId);
        verify(financeInfoRepository, times(1)).save(any(FinanceInfo.class));
    }

    @Test
    @DisplayName("Deve lançar exceção quando despesa deixa patrimônio líquido negativo")
    void shouldThrowExceptionWhenExpenseResultsInNegativeNetWorth() {
        BigDecimal expenseValue = new BigDecimal("60000.00");
        when(financeInfoRepository.findByClientId(clientId)).thenReturn(Optional.of(financeInfo));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> financeInfoService.updateNetWorthAfterExpense(clientId, expenseValue)
        );

        assertTrue(exception.getMessage().contains("Patrimônio líquido não pode ficar negativo"));
        verify(financeInfoRepository, times(1)).findByClientId(clientId);
        verify(financeInfoRepository, never()).save(any(FinanceInfo.class));
    }

    @Test
    @DisplayName("Deve atualizar patrimônio líquido após receita")
    void shouldUpdateNetWorthAfterRevenue() {
        BigDecimal revenueValue = new BigDecimal("10000.00");
        BigDecimal expectedNetWorth = new BigDecimal("60000.00");

        when(financeInfoRepository.findByClientId(clientId)).thenReturn(Optional.of(financeInfo));
        when(financeInfoRepository.save(any(FinanceInfo.class))).thenAnswer(invocation -> {
            FinanceInfo saved = invocation.getArgument(0);
            assertEquals(expectedNetWorth, saved.getNetWorth());
            return saved;
        });

        FinanceInfoDTO result = financeInfoService.updateNetWorthAfterRevenue(clientId, revenueValue);

        assertNotNull(result);
        verify(financeInfoRepository, times(1)).findByClientId(clientId);
        verify(financeInfoRepository, times(1)).save(any(FinanceInfo.class));
    }

    @Test
    @DisplayName("Deve tratar patrimônio líquido nulo como zero ao adicionar despesa")
    void shouldTreatNullNetWorthAsZeroWhenAddingExpense() {
        financeInfo.setNetWorth(null);
        BigDecimal expenseValue = new BigDecimal("100.00");

        when(financeInfoRepository.findByClientId(clientId)).thenReturn(Optional.of(financeInfo));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> financeInfoService.updateNetWorthAfterExpense(clientId, expenseValue)
        );

        assertTrue(exception.getMessage().contains("Patrimônio líquido não pode ficar negativo"));
    }

    @Test
    @DisplayName("Deve tratar patrimônio líquido nulo como zero ao adicionar receita")
    void shouldTreatNullNetWorthAsZeroWhenAddingRevenue() {
        financeInfo.setNetWorth(null);
        BigDecimal revenueValue = new BigDecimal("1000.00");
        BigDecimal expectedNetWorth = new BigDecimal("1000.00");

        when(financeInfoRepository.findByClientId(clientId)).thenReturn(Optional.of(financeInfo));
        when(financeInfoRepository.save(any(FinanceInfo.class))).thenAnswer(invocation -> {
            FinanceInfo saved = invocation.getArgument(0);
            assertEquals(expectedNetWorth, saved.getNetWorth());
            return saved;
        });

        FinanceInfoDTO result = financeInfoService.updateNetWorthAfterRevenue(clientId, revenueValue);

        assertNotNull(result);
    }

    @Test
    @DisplayName("Deve deletar informações financeiras com sucesso")
    void shouldDeleteFinanceInfo() {
        when(financeInfoRepository.existsById(financeInfoId)).thenReturn(true);
        doNothing().when(financeInfoRepository).deleteById(financeInfoId);

        assertDoesNotThrow(() -> financeInfoService.deleteFinanceInfo(financeInfoId));

        verify(financeInfoRepository, times(1)).existsById(financeInfoId);
        verify(financeInfoRepository, times(1)).deleteById(financeInfoId);
    }

    @Test
    @DisplayName("Deve lançar exceção ao tentar deletar informações financeiras inexistentes")
    void shouldThrowExceptionWhenDeletingNonExistentFinanceInfo() {
        when(financeInfoRepository.existsById(financeInfoId)).thenReturn(false);

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            financeInfoService.deleteFinanceInfo(financeInfoId);
        });

        assertTrue(exception.getMessage().contains("não encontradas"));
        verify(financeInfoRepository, times(1)).existsById(financeInfoId);
        verify(financeInfoRepository, never()).deleteById(any(UUID.class));
    }

    @Test
    @DisplayName("Deve atualizar múltiplos campos ao mesmo tempo")
    void shouldUpdateMultipleFieldsAtOnce() {
        updateDTO.setIncome(new BigDecimal("7000.00"));
        updateDTO.setProfission("Arquiteto");
        updateDTO.setNetWorth(new BigDecimal("70000.00"));

        when(financeInfoRepository.findByClientId(clientId)).thenReturn(Optional.of(financeInfo));
        when(financeInfoRepository.save(any(FinanceInfo.class))).thenReturn(financeInfo);

        FinanceInfoDTO result = financeInfoService.updateFinanceInfo(clientId, updateDTO);

        assertNotNull(result);
        verify(financeInfoRepository, times(1)).findByClientId(clientId);
        verify(financeInfoRepository, times(1)).save(any(FinanceInfo.class));
    }
}
