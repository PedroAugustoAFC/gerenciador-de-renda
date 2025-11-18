package com.nassau.gerenciador_de_renda.api.report.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nassau.gerenciador_de_renda.api.expense.model.Expense;
import com.nassau.gerenciador_de_renda.api.goal.model.Goal;
import com.nassau.gerenciador_de_renda.api.revenue.model.Revenue;
import lombok.Data;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Data
public class FinancialReportDTO {

    @JsonProperty("report_id")
    private String reportId;

    @JsonProperty("user_id")
    private Integer userId;

    @JsonProperty("period_start")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate periodStart;

    @JsonProperty("period_end")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate periodEnd;

    private List<TransactionItem> transactions;
    private List<RevenueItem> revenues;
    private List<MetaItem> metas;

    @Data
    public static class TransactionItem {
        private String id;

        @JsonFormat(pattern = "yyyy-MM-dd")
        private LocalDate date;

        private BigDecimal amount;
        private String category;
        private String description;
        private Boolean recurring;

        public TransactionItem(Expense expense) {
            this.id = expense.getId().toString();
            this.date = expense.getDatePaid();
            this.amount = expense.getAmount();
            this.category = expense.getCategory().getDisplayName();
            this.description = expense.getDescription() != null ?
                    expense.getDescription() : "Despesa";
            this.recurring = expense.getPaymentMethod() != null &&
                    expense.getPaymentMethod().getDisplayName().contains("automático");
        }
    }

    @Data
    public static class RevenueItem {
        private String id;

        @JsonFormat(pattern = "yyyy-MM-dd")
        private LocalDate date;

        private BigDecimal amount;
        private String source;

        public RevenueItem(Revenue revenue) {
            this.id = revenue.getId().toString();
            this.date = revenue.getDatePaid();
            this.amount = revenue.getAmount();
            this.source = revenue.getCategory() != null ?
                    revenue.getCategory().getDisplayName() : "Outros";
        }
    }

    @Data
    public static class MetaItem {
        private String id;
        private String name;
        private BigDecimal target;
        private BigDecimal accumulated;
        private BigDecimal progressPercentage;

        @JsonFormat(pattern = "yyyy-MM-dd")
        private LocalDate deadline;

        public MetaItem(Goal goal, BigDecimal currentNetWorth) {
            this.id = goal.getId().toString();
            this.name = goal.getDescription();
            this.target = goal.getTargetAmount();
            this.deadline = goal.getTargetDate();
            this.accumulated = goal.getAccumulated();

            if (this.target.compareTo(BigDecimal.ZERO) > 0) {
                this.progressPercentage = this.accumulated
                        .divide(this.target, 4, RoundingMode.HALF_UP)
                        .multiply(new BigDecimal("100"))
                        .setScale(2, RoundingMode.HALF_UP);

                if (this.progressPercentage.compareTo(new BigDecimal("100")) > 0) {
                    this.progressPercentage = new BigDecimal("100.00");
                }
            }
            else {
                this.progressPercentage = BigDecimal.ZERO;
            }
        }
    }

    public FinancialReportDTO(UUID clientId, LocalDate periodStart, LocalDate periodEnd,
                              List<Expense> expenses, List<Revenue> revenues,
                              List<Goal> goals, BigDecimal clientNetWorth) {
        this.reportId = UUID.randomUUID().toString();
        this.userId = Math.abs(clientId.hashCode());
        this.periodStart = periodStart;
        this.periodEnd = periodEnd;

        this.transactions = expenses.stream()
                .map(TransactionItem::new)
                .collect(Collectors.toList());

        this.revenues = revenues.stream()
                .map(RevenueItem::new)
                .collect(Collectors.toList());

        this.metas = goals.stream()
                .map(goal -> new MetaItem(goal, clientNetWorth))
                .collect(Collectors.toList());
    }
}