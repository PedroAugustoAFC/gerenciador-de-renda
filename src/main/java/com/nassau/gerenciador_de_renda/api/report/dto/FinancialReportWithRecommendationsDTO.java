package com.nassau.gerenciador_de_renda.api.report.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.nassau.gerenciador_de_renda.api.ranker.dto.RankedRecommendationsDTO;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class FinancialReportWithRecommendationsDTO {
    private FinancialReportDTO report;
    private RankedRecommendationsDTO recommendations;

    @JsonProperty("has_recommendations")
    public boolean hasRecommendations() {
        return recommendations != null &&
                recommendations.getCandidates() != null &&
                !recommendations.getCandidates().isEmpty();
    }

    @JsonProperty("recommendations_count")
    public Integer getRecommendationsCount() {
        return hasRecommendations() ? recommendations.getNCandidates() : 0;
    }
}

