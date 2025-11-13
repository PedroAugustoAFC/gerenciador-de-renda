package com.nassau.gerenciador_de_renda.api.revenue.service;

import com.nassau.gerenciador_de_renda.api.client.model.Client;
import com.nassau.gerenciador_de_renda.api.exceptions.ResourceAlreadyRegisteredException;
import com.nassau.gerenciador_de_renda.api.exceptions.ResourceNotFoundException;
import com.nassau.gerenciador_de_renda.api.expense.model.expenseEnum.ExpenseCategory;
import com.nassau.gerenciador_de_renda.api.financeInfo.model.FinanceInfo;
import com.nassau.gerenciador_de_renda.api.financeInfo.service.FinanceInfoService;
import com.nassau.gerenciador_de_renda.api.revenue.dto.RevenueDTO;
import com.nassau.gerenciador_de_renda.api.revenue.dto.RevenueReportDTO;
import com.nassau.gerenciador_de_renda.api.revenue.dto.RevenueUpdateDTO;
import com.nassau.gerenciador_de_renda.api.revenue.model.Revenue;
import com.nassau.gerenciador_de_renda.api.revenue.model.categoryEnum.RevenueCategory;
import com.nassau.gerenciador_de_renda.api.revenue.repository.RevenueRepository;
import com.nassau.gerenciador_de_renda.api.validator.FinancialDateValidator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class RevenueService {

    @Autowired
    private RevenueRepository revenueRepository;

    @Autowired
    private FinancialDateValidator financialDateValidator;

    @Autowired
    private FinanceInfoService financeInfoService;

    @Transactional(readOnly = true)
    public List<RevenueDTO> getAllRevenuesByClient(UUID clientId) {
        return revenueRepository.findRevenuesByClientId(clientId)
                .stream()
                .map(RevenueDTO::new)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public RevenueReportDTO generateRevenueReport(UUID clientId, LocalDate startDate,
                                                  LocalDate endDate, String category) {
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("Data inicial não pode ser posterior à data final");
        }

        RevenueCategory categoryEnum = null;
        boolean isFilteredByCategory = false;

        if (category != null && !category.trim().isEmpty()) {
            try {
                categoryEnum = RevenueCategory.fromDisplayName(category.trim());
                if (categoryEnum == RevenueCategory.NENHUM) {
                    categoryEnum = null;
                } else {
                    isFilteredByCategory = true;
                }
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Categoria inválida: " + category);
            }
        }

        List<Revenue> revenues = revenueRepository.findRevenuesForReportWithClient(
                clientId, startDate, endDate, categoryEnum
        );

        if (revenues.isEmpty()) {
            throw new IllegalArgumentException("Nenhuma receita encontrada para o período informado");
        }

        Client client = revenues.get(0).getClient();

        return new RevenueReportDTO(client, startDate, endDate, revenues, isFilteredByCategory);
    }

    public RevenueDTO saveRevenue(Revenue revenue) {
        financialDateValidator.validateRevenueDate(revenue.getDatePaid());

        revenue.setDateCreated(LocalDateTime.now());
        Revenue savedRevenue = revenueRepository.save(revenue);
        return new RevenueDTO(savedRevenue);
    }

    public RevenueDTO updateRevenue(UUID id, RevenueUpdateDTO updatedRevenue){
        Revenue existingRevenue = revenueRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Despesa com id " + id + " não encontrada"));

        if(updatedRevenue.getDescription() != null){
            if(existingRevenue.getDescription().equals(updatedRevenue.getDescription())){
                throw new ResourceAlreadyRegisteredException("Descrição igual a anterior");
            }
            existingRevenue.setDescription(updatedRevenue.getDescription());
        }

        if(updatedRevenue.getAmount() != null && updatedRevenue.getAmount().compareTo(BigDecimal.ZERO) != 0){
            if(existingRevenue.getAmount().compareTo(updatedRevenue.getAmount()) == 0){
                throw new ResourceAlreadyRegisteredException("Valor igual ao anterior");
            }
            existingRevenue.setAmount(updatedRevenue.getAmount());
        }

        if(updatedRevenue.getDatePaid() != null) {
            if(existingRevenue.getDatePaid().equals(updatedRevenue.getDatePaid())) {
                throw new ResourceAlreadyRegisteredException("Data igual a anterior");
            }
            financialDateValidator.validateRevenueDate(updatedRevenue.getDatePaid());
            existingRevenue.setDatePaid(updatedRevenue.getDatePaid());
        }

        Revenue savedRevenue = revenueRepository.save(existingRevenue);
        return new RevenueDTO(savedRevenue);

    }

    @Transactional
    public void deleteRevenue(UUID id) {
        Revenue revenue = revenueRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Receita com id " + id + " não encontrada"));

        LocalDate today = LocalDate.now();

        if (!revenue.getDatePaid().isBefore(today)) {
            BigDecimal revenueValue = revenue.getAmount().negate();
            financeInfoService.updateNetWorthAfterRevenue(revenue.getClientId(), revenueValue);
        }

        revenueRepository.deleteById(id);
    }


}
