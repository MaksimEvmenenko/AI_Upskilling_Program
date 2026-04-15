package com.example.logviewer.exception;

public class DynamoConnectionException extends RuntimeException {

    public DynamoConnectionException(String message, Throwable cause) {
        super(message, cause);
    }
}
