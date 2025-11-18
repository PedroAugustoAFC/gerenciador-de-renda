package com.nassau.gerenciador_de_renda.api.exceptions;

public class RankerServiceUnavailableException extends RuntimeException {

    public RankerServiceUnavailableException(String message) {
        super(message);
    }

    public RankerServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
