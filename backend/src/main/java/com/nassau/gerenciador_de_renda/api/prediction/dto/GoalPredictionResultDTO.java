package com.nassau.gerenciador_de_renda.api.prediction.dto;
import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;

@Data
@Builder
public class GoalPredictionResultDTO {
    private String goalDescription;
    private double successProbability;

    private BigDecimal currentMonthlyContribution;
    private BigDecimal recommendedMonthlyContribution;

    // NOVOS CAMPOS
    private BigDecimal worstCaseScenario;
    private BigDecimal bestCaseScenario;

    private String recommendationMessage;
}