package com.nassau.gerenciador_de_renda.api.validator;

import com.nassau.gerenciador_de_renda.api.exceptions.IllegalArgumentException;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

@Component
public class FinancialDateValidator {

    private static final int MAX_DAYS_LATE = 10;
    private static final int MAX_DAYS_ADVANCE = 30;
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public void validateTransactionDate(LocalDate date, String transactionType) {
        if (date == null) {
            throw new IllegalArgumentException(
                    String.format("Data da %s não pode ser nula", transactionType)
            );
        }

        LocalDate today = LocalDate.now();
        long daysDifference = ChronoUnit.DAYS.between(today, date);

        if (daysDifference < -MAX_DAYS_LATE) {
            throwLateTransactionException(date, transactionType, Math.abs(daysDifference), today);
        }

        if (daysDifference > MAX_DAYS_ADVANCE) {
            throwAdvancedTransactionException(date, transactionType, today);
        }

    }

    public void validateExpenseDate(LocalDate expenseDate) {
        validateTransactionDate(expenseDate, "despesa");
    }

    public void validateRevenueDate(LocalDate revenueDate) {
        validateTransactionDate(revenueDate, "receita");
    }

    public String getValidPeriodMessage(String transactionType) {
        LocalDate today = LocalDate.now();
        return String.format(
                "Você pode cadastrar %ss entre %s e %s",
                transactionType,
                today.minusDays(MAX_DAYS_LATE).format(FORMATTER),
                today.plusDays(MAX_DAYS_ADVANCE).format(FORMATTER)
        );
    }

    public boolean isDateValid(LocalDate date) {
        if (date == null) {
            return false;
        }

        LocalDate today = LocalDate.now();
        long daysDifference = ChronoUnit.DAYS.between(today, date);

        return daysDifference >= -MAX_DAYS_LATE && daysDifference <= MAX_DAYS_ADVANCE;
    }

    private void throwLateTransactionException(LocalDate date, String transactionType,
                                               long daysLate, LocalDate today) {
        String message = String.format(
                "Ops! Essa %s está %d dias atrasada. 😅 " +
                        "Você pode cadastrar %ss de até %d dias atrás (desde %s). " +
                        "Que tal se lembrar de cadastrar suas %ss mais cedo na próxima vez? " +
                        "Assim você mantém seu controle financeiro sempre em dia! 📊",
                transactionType,
                daysLate,
                transactionType,
                MAX_DAYS_LATE,
                today.minusDays(MAX_DAYS_LATE).format(FORMATTER),
                transactionType
        );
        throw new IllegalArgumentException(message);
    }

    private void throwAdvancedTransactionException(LocalDate date, String transactionType,
                                                   LocalDate today) {
        String message = String.format(
                "Calma lá! Você está se adiantando demais! 🚀 " +
                        "Você pode cadastrar %ss de até %d dias no futuro (até %s). " +
                        "A %s que você tentou cadastrar é para %s, que está muito longe ainda. " +
                        "Cadastre essa %s quando estiver mais próxima! ⏰",
                transactionType,
                MAX_DAYS_ADVANCE,
                today.plusDays(MAX_DAYS_ADVANCE).format(FORMATTER),
                transactionType,
                date.format(FORMATTER),
                transactionType
        );
        throw new IllegalArgumentException(message);
    }

    public ValidationLimits getLimits() {
        return new ValidationLimits(MAX_DAYS_LATE, MAX_DAYS_ADVANCE);
    }

    public static class ValidationLimits {
        private final int maxDaysLate;
        private final int maxDaysAdvance;

        public ValidationLimits(int maxDaysLate, int maxDaysAdvance) {
            this.maxDaysLate = maxDaysLate;
            this.maxDaysAdvance = maxDaysAdvance;
        }

        public int getMaxDaysLate() {
            return maxDaysLate;
        }

        public int getMaxDaysAdvance() {
            return maxDaysAdvance;
        }
    }
}
