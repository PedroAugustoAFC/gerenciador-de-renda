package com.nassau.gerenciador_de_renda.api.ranker.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nassau.gerenciador_de_renda.api.exceptions.RankerServiceUnavailableException;
import com.nassau.gerenciador_de_renda.api.report.dto.FinancialReportDTO;
import com.nassau.gerenciador_de_renda.api.ranker.dto.RankedRecommendationsDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;

import java.util.HashMap;
import java.util.Map;

@Component
public class RankerClient {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final String rankerServiceUrl;

    public RankerClient(
            RestTemplate restTemplate,
            ObjectMapper objectMapper,
            @Value("${ranker.service.url:http://localhost:8000}") String rankerServiceUrl) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.rankerServiceUrl = rankerServiceUrl;
    }

    public RankedRecommendationsDTO getRankedRecommendations(
            FinancialReportDTO report,
            Integer shapTopK) throws RankerServiceException {

        try {
            String url = rankerServiceUrl + "/rank";

            Map<String, Object> payload = new HashMap<>();
            payload.put("report", report);
            if (shapTopK != null && shapTopK > 0) {
                payload.put("shap_top_k", shapTopK);
            }

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(payload, headers);

            ResponseEntity<RankedRecommendationsDTO> response = restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    request,
                    RankedRecommendationsDTO.class
            );

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                return response.getBody();
            } else {
                throw new RankerServiceException(
                        "Resposta inválida do serviço ranker: " + response.getStatusCode());
            }

        } catch (HttpClientErrorException | HttpServerErrorException e) {
            String errorBody = e.getResponseBodyAsString();
            throw new RankerServiceException(
                    "Erro ao chamar serviço de recomendações: " + e.getStatusCode() + " - " + errorBody, e);
        } catch (Exception e) {
            throw new RankerServiceUnavailableException(
                    "Serviço de recomendações indisponível no momento.", e);
        }

    }

    public RankedRecommendationsDTO getRankedRecommendations(FinancialReportDTO report)
            throws RankerServiceException {
        return getRankedRecommendations(report, 5);
    }

    public boolean isHealthy() {
        try {
            String url = rankerServiceUrl + "/health";
            ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);
            return response.getStatusCode() == HttpStatus.OK;
        } catch (Exception e) {
            return false;
        }
    }

    public static class RankerServiceException extends Exception {
        public RankerServiceException(String message) {
            super(message);
        }

        public RankerServiceException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
