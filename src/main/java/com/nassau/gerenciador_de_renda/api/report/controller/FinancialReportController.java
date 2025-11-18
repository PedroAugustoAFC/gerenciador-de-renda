package com.nassau.gerenciador_de_renda.api.report.controller;

import com.nassau.gerenciador_de_renda.api.report.dto.ClientFinancialReportDTO;
import com.nassau.gerenciador_de_renda.api.report.dto.FinancialReportDTO;
import com.nassau.gerenciador_de_renda.api.report.dto.FinancialReportWithRecommendationsDTO;
import com.nassau.gerenciador_de_renda.api.report.service.FinancialReportService;
import com.nassau.gerenciador_de_renda.api.security.ValidateAccessService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/client/{id}/financial-report")
public class FinancialReportController {

    @Autowired
    private FinancialReportService financialReportService;

    @Autowired
    private ValidateAccessService validateAccessService;

    @GetMapping
    public ResponseEntity<FinancialReportDTO> generateCompleteFinancialReport(
            @PathVariable("id") UUID clientId,
            @RequestParam(value = "startDate")
            @DateTimeFormat(pattern = "dd/MM/yyyy") LocalDate startDate,
            @RequestParam(value = "endDate")
            @DateTimeFormat(pattern = "dd/MM/yyyy") LocalDate endDate,
            HttpServletRequest request) {

        validateAccessService.validateClientAccess(clientId, request);

        FinancialReportDTO report = financialReportService
                .generateCompleteFinancialReport(clientId, startDate, endDate);

        return ResponseEntity.ok(report);
    }

    @GetMapping("/with-recommendations")
    public ResponseEntity<ClientFinancialReportDTO> generateReportWithRecommendations(
            @PathVariable("id") UUID clientId,
            @RequestParam(value = "startDate")
            @DateTimeFormat(pattern = "dd/MM/yyyy") LocalDate startDate,
            @RequestParam(value = "endDate")
            @DateTimeFormat(pattern = "dd/MM/yyyy") LocalDate endDate,
            @RequestParam(value = "shapTopK", required = false, defaultValue = "5") Integer shapTopK,
            HttpServletRequest request) {

        validateAccessService.validateClientAccess(clientId, request);

        FinancialReportWithRecommendationsDTO reportWithRecs = financialReportService
                .generateReportWithRecommendations(clientId, startDate, endDate, shapTopK);

        ClientFinancialReportDTO clientResponse = new ClientFinancialReportDTO(
                reportWithRecs.getReport(),
                reportWithRecs.getRecommendations()
        );

        return ResponseEntity.ok(clientResponse);
    }

    @GetMapping("/ranker/health")
    public ResponseEntity<Map<String, Object>> checkRankerHealth() {
        boolean isHealthy = financialReportService.isRankerServiceHealthy();

        return ResponseEntity.ok(Map.of(
                "ranker_service_healthy", isHealthy,
                "status", isHealthy ? "ok" : "unavailable"
        ));
    }
}
