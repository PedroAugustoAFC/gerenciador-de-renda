package com.nassau.gerenciador_de_renda.api.exceptions;

public class RankerServiceException extends RuntimeException {

    public RankerServiceException(String message) {
        super(message);
    }

    public RankerServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
