package com.nassau.gerenciador_de_renda.api.goal.dto;

import jakarta.validation.constraints.DecimalMin;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class GoalContributionDTO {
    @DecimalMin(value = "0.01")
    private BigDecimal amount;
}

