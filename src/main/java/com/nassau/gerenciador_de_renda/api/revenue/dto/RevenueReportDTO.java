package com.nassau.gerenciador_de_renda.api.revenue.dto;

import com.nassau.gerenciador_de_renda.api.client.model.Client;
import com.nassau.gerenciador_de_renda.api.revenue.model.Revenue;
import lombok.Data;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Data
public class RevenueReportDTO {
    private String clientName;
    private String clientEmail;
    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal totalRevenue;
    private Integer totalTransactions;
    private BigDecimal averageRevenue;
    private List<RevenueByCategoryDTO> revenuesByCategory;
    private List<RevenueDTO> revenues;
    private boolean isFilteredByCategory;

    public RevenueReportDTO(Client client, LocalDate startDate, LocalDate endDate,
                            List<Revenue> revenues, boolean isFilteredByCategory) {
        this.clientName = client.getName();
        this.clientEmail = client.getEmail();
        this.startDate = startDate;
        this.endDate = endDate;
        this.isFilteredByCategory = isFilteredByCategory;
        this.revenues = revenues.stream().map(RevenueDTO::new).collect(Collectors.toList());
        this.totalTransactions = revenues.size();
        this.totalRevenue = revenues.stream()
                .map(Revenue::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        this.averageRevenue = totalTransactions > 0
                ? totalRevenue.divide(new BigDecimal(totalTransactions), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        if (!isFilteredByCategory) {
            this.revenuesByCategory = revenues.stream()
                    .collect(Collectors.groupingBy(Revenue::getCategory))
                    .entrySet().stream()
                    .map(entry -> {
                        BigDecimal categoryTotal = entry.getValue().stream()
                                .map(Revenue::getAmount)
                                .reduce(BigDecimal.ZERO, BigDecimal::add);

                        BigDecimal percentage = totalRevenue.compareTo(BigDecimal.ZERO) > 0
                                ? categoryTotal.divide(totalRevenue, 4, RoundingMode.HALF_UP)
                                .multiply(new BigDecimal("100"))
                                : BigDecimal.ZERO;

                        RevenueByCategoryDTO dto = new RevenueByCategoryDTO(
                                entry.getKey(),
                                categoryTotal,
                                entry.getValue().size()
                        );
                        dto.setPercentage(percentage);
                        return dto;
                    })
                    .sorted(Comparator.comparing(RevenueByCategoryDTO::getTotal).reversed())
                    .collect(Collectors.toList());
        } else {
            this.revenuesByCategory = new ArrayList<>();
        }
    }
}

