package com.nassau.gerenciador_de_renda.api.report.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.nassau.gerenciador_de_renda.api.ranker.dto.RankedRecommendationsDTO;
import lombok.Data;

import java.util.List;
import java.util.stream.Collectors;

@Data
public class ClientFinancialReportDTO {

    private FinancialReportDTO report;

    private List<RecommendationMessage> recommendations;

    @JsonProperty("has_recommendations")
    private boolean hasRecommendations;

    @JsonProperty("recommendations_count")
    private Integer recommendationsCount;

    @Data
    public static class RecommendationMessage {

        private Integer rank;

        @JsonProperty("message_short")
        private String messageShort;

        @JsonProperty("message_detail")
        private String messageDetail;

        public RecommendationMessage(RankedRecommendationsDTO.RankedCandidate candidate) {
            this.rank = candidate.getRank();
            this.messageShort = candidate.getMessageShort();
            this.messageDetail = candidate.getMessageDetail();
        }
    }

    public ClientFinancialReportDTO(FinancialReportDTO report,
                                    RankedRecommendationsDTO rankedRecommendations) {
        this.report = report;

        if (rankedRecommendations != null &&
                rankedRecommendations.getCandidates() != null &&
                !rankedRecommendations.getCandidates().isEmpty()) {

            this.recommendations = rankedRecommendations.getCandidates().stream()
                    .map(RecommendationMessage::new)
                    .collect(Collectors.toList());

            this.hasRecommendations = true;
            this.recommendationsCount = rankedRecommendations.getNCandidates();
        } else {
            this.recommendations = List.of();
            this.hasRecommendations = false;
            this.recommendationsCount = 0;
        }
    }
}
