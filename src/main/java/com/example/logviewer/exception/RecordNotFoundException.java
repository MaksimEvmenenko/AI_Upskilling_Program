package com.example.logviewer.exception;

public class RecordNotFoundException extends RuntimeException {

    public RecordNotFoundException(String recordId) {
        super("No record found with id: " + recordId);
    }
}
