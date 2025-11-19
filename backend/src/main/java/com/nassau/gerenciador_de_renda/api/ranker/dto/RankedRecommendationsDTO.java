package com.nassau.gerenciador_de_renda.api.ranker.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class RankedRecommendationsDTO {

    @JsonProperty("report_id")
    private String reportId;

    @JsonProperty("n_candidates")
    private Integer nCandidates;

    private List<RankedCandidate> candidates;

    private String warning;

    @Data
    public static class RankedCandidate {
        @JsonProperty("candidate_id")
        private String candidateId;

        private String type;
        private Double score;

        @JsonProperty("score_norm")
        private Double scoreNorm;

        private Integer rank;

        @JsonProperty("top_features")
        private List<TopFeature> topFeatures;

        private Map<String, Object> candidate;

        @JsonProperty("message_short")
        private String messageShort;

        @JsonProperty("message_detail")
        private String messageDetail;
    }

    @Data
    public static class TopFeature {
        private String feature;

        @JsonProperty("shap_value")
        private Double shapValue;
    }
}
