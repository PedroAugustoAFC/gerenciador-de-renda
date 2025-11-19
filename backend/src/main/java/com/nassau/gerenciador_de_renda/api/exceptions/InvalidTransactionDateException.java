package com.nassau.gerenciador_de_renda.api.exceptions;

import lombok.Data;

@Data
public class InvalidTransactionDateException extends RuntimeException {

    private final String transactionType;
    private final int daysOutOfRange;
    private final boolean isLate;

    public InvalidTransactionDateException(String message, String transactionType,
                                           int daysOutOfRange, boolean isLate) {
        super(message);
        this.transactionType = transactionType;
        this.daysOutOfRange = daysOutOfRange;
        this.isLate = isLate;
    }

    public InvalidTransactionDateException(String message) {
        super(message);
        this.transactionType = "transação";
        this.daysOutOfRange = 0;
        this.isLate = false;
    }

    public String getTransactionType() {
        return transactionType;
    }

    public int getDaysOutOfRange() {
        return daysOutOfRange;
    }

    public boolean isLate() {
        return isLate;
    }

    public boolean isAdvanced() {
        return !isLate;
    }
}
