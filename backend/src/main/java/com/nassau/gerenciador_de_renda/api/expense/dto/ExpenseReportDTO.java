package com.nassau.gerenciador_de_renda.api.expense.dto;

import com.nassau.gerenciador_de_renda.api.client.model.Client;
import com.nassau.gerenciador_de_renda.api.expense.model.Expense;
import lombok.Data;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Data
public class ExpenseReportDTO {

    private ClientInfo client;
    private LocalDate startDate;
    private LocalDate endDate;
    private List<ExpenseItem> expenses;
    private Map<String, CategorySummary> categorySummary;
    private BigDecimal totalAmount;
    private Integer totalExpenses;
    private LocalDateTime generatedAt;
    private String reportNumber;
    private boolean filteredByCategory;

    @Data
    public static class ClientInfo {
        private UUID id;
        private String name;
        private String email;

        public ClientInfo(Client client) {
            this.id = client.getId();
            this.name = client.getName();
            this.email = client.getEmail();
        }

    }

    @Data
    public static class ExpenseItem {
        private UUID id;
        private String description;
        private BigDecimal amount;
        private LocalDate datePaid;
        private String category;
        private String paymentMethod;

        public ExpenseItem(Expense expense) {
            this.id = expense.getId();
            this.description = expense.getDescription();
            this.amount = expense.getAmount();
            this.datePaid = expense.getDatePaid();
            this.category = expense.getCategory().getDisplayName();
            this.paymentMethod = expense.getPaymentMethod() != null ?
                    expense.getPaymentMethod().getDisplayName() : "Não especificado";
        }
    }

    @Data
    public static class CategorySummary {
        private String categoryName;
        private BigDecimal totalAmount;
        private Integer count;
        private BigDecimal percentage;

        public CategorySummary(String categoryName, BigDecimal totalAmount, Integer count) {
            this.categoryName = categoryName;
            this.totalAmount = totalAmount;
            this.count = count;
        }
    }

    public ExpenseReportDTO(Client client, LocalDate startDate, LocalDate endDate,
                            List<Expense> expenses, boolean filteredByCategory) {
        this.client = new ClientInfo(client);
        this.startDate = startDate;
        this.endDate = endDate;
        this.expenses = expenses.stream()
                .map(ExpenseItem::new)
                .collect(Collectors.toList());
        this.totalExpenses = expenses.size();
        this.totalAmount = expenses.stream()
                .map(Expense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        this.filteredByCategory = filteredByCategory;

        if (filteredByCategory) {
            this.categorySummary = buildCategorySummaryWithoutPercentage(expenses);
        } else {
            this.categorySummary = buildCategorySummaryWithPercentage(expenses);
        }

        this.generatedAt = LocalDateTime.now();
        this.reportNumber = generateReportNumber();
    }

    private Map<String, CategorySummary> buildCategorySummaryWithPercentage(List<Expense> expenses) {
        Map<String, CategorySummary> summary = new LinkedHashMap<>();

        Map<String, List<Expense>> groupedByCategory = expenses.stream()
                .collect(Collectors.groupingBy(e -> e.getCategory().getDisplayName()));

        groupedByCategory.forEach((category, categoryExpenses) -> {
            BigDecimal categoryTotal = categoryExpenses.stream()
                    .map(Expense::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            CategorySummary cs = new CategorySummary(
                    category,
                    categoryTotal,
                    categoryExpenses.size()
            );

            if (totalAmount.compareTo(BigDecimal.ZERO) > 0) {
                cs.setPercentage(categoryTotal
                        .divide(totalAmount, 4, RoundingMode.HALF_UP)
                        .multiply(new BigDecimal("100"))
                        .setScale(2, RoundingMode.HALF_UP));
            }

            summary.put(category, cs);
        });

        return summary;
    }

    private Map<String, CategorySummary> buildCategorySummaryWithoutPercentage(List<Expense> expenses) {
        Map<String, CategorySummary> summary = new LinkedHashMap<>();

        Map<String, List<Expense>> groupedByCategory = expenses.stream()
                .collect(Collectors.groupingBy(e -> e.getCategory().getDisplayName()));

        groupedByCategory.forEach((category, categoryExpenses) -> {
            BigDecimal categoryTotal = categoryExpenses.stream()
                    .map(Expense::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            CategorySummary cs = new CategorySummary(
                    category,
                    categoryTotal,
                    categoryExpenses.size()
            );

            summary.put(category, cs);
        });

        return summary;
    }

    private String generateReportNumber() {
        return "REL-" + LocalDateTime.now().format(
                DateTimeFormatter.ofPattern("yyyyMMddHHmmss")
        );
    }
}
