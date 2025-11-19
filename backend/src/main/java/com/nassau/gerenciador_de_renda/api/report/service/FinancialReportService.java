package com.nassau.gerenciador_de_renda.api.report.service;

import com.nassau.gerenciador_de_renda.api.expense.model.Expense;
import com.nassau.gerenciador_de_renda.api.expense.repository.ExpenseRepository;
import com.nassau.gerenciador_de_renda.api.financeInfo.service.FinanceInfoService;
import com.nassau.gerenciador_de_renda.api.goal.model.Goal;
import com.nassau.gerenciador_de_renda.api.goal.repository.GoalRepository;
import com.nassau.gerenciador_de_renda.api.ranker.client.RankerClient;
import com.nassau.gerenciador_de_renda.api.ranker.dto.RankedRecommendationsDTO;
import com.nassau.gerenciador_de_renda.api.report.dto.FinancialReportDTO;
import com.nassau.gerenciador_de_renda.api.report.dto.FinancialReportWithRecommendationsDTO;
import com.nassau.gerenciador_de_renda.api.revenue.model.Revenue;
import com.nassau.gerenciador_de_renda.api.revenue.repository.RevenueRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class FinancialReportService {

    private static final Logger logger = LoggerFactory.getLogger(FinancialReportService.class);

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private RevenueRepository revenueRepository;

    @Autowired
    private GoalRepository goalRepository;

    @Autowired
    private FinanceInfoService financeInfoService;

    @Autowired
    private RankerClient rankerClient;

    @Transactional(readOnly = true)
    public FinancialReportDTO generateCompleteFinancialReport(
            UUID clientId,
            LocalDate startDate,
            LocalDate endDate) {

        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException(
                    "Data inicial não pode ser posterior à data final");
        }

        List<Expense> expenses = expenseRepository
                .findExpensesForReportWithClient(clientId, startDate, endDate, null);

        List<Revenue> revenues = revenueRepository
                .findRevenuesForReportWithClient(clientId, startDate, endDate, null);

        List<Goal> goals = goalRepository
                .findGoalsByClientId(clientId);

        BigDecimal clientNetWorth = financeInfoService
                .getNetWorth(clientId)
                .orElse(BigDecimal.ZERO);

        return new FinancialReportDTO(
                clientId,
                startDate,
                endDate,
                expenses,
                revenues,
                goals,
                clientNetWorth
        );
    }

    @Transactional(readOnly = true)
    public FinancialReportWithRecommendationsDTO generateReportWithRecommendations(
            UUID clientId,
            LocalDate startDate,
            LocalDate endDate,
            Integer shapTopK) {

        FinancialReportDTO report = generateCompleteFinancialReport(clientId, startDate, endDate);

        RankedRecommendationsDTO recommendations;

        try {
            recommendations = rankerClient.getRankedRecommendations(report, shapTopK);
        } catch (RankerClient.RankerServiceException e) {
            throw new com.nassau.gerenciador_de_renda.api.exceptions.RankerServiceException(
                    "Erro ao processar recomendações do modelo", e);
        } catch (Exception e) {
            throw new com.nassau.gerenciador_de_renda.api.exceptions.RankerServiceUnavailableException(
                    "Serviço de recomendações indisponível", e);
        }

        logger.info("Recomendações recebidas do modelo: {} candidatos",
                recommendations.getNCandidates());

        return new FinancialReportWithRecommendationsDTO(report, recommendations);
    }


    @Transactional(readOnly = true)
    public FinancialReportWithRecommendationsDTO generateReportWithRecommendations(
            UUID clientId,
            LocalDate startDate,
            LocalDate endDate) {
        return generateReportWithRecommendations(clientId, startDate, endDate, 5);
    }

    public boolean isRankerServiceHealthy() {
        return rankerClient.isHealthy();
    }
}
