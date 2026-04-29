package com.example.logviewer.model;

import java.util.Map;

public class LogRecord {

    private String recordId;
    private String timestamp;
    private Map<String, Object> eventDetails;
    private Map<String, Object> additionalAttributes;
    private String stackTrace;

    public LogRecord() {}

    public LogRecord(String recordId,
                     String timestamp,
                     Map<String, Object> eventDetails,
                     Map<String, Object> additionalAttributes) {
        this.recordId = recordId;
        this.timestamp = timestamp;
        this.eventDetails = eventDetails;
        this.additionalAttributes = additionalAttributes;
    }

    public String getRecordId() {
        return recordId;
    }

    public void setRecordId(String recordId) {
        this.recordId = recordId;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    public Map<String, Object> getEventDetails() {
        return eventDetails;
    }

    public void setEventDetails(Map<String, Object> eventDetails) {
        this.eventDetails = eventDetails;
    }

    public Map<String, Object> getAdditionalAttributes() {
        return additionalAttributes;
    }

    public void setAdditionalAttributes(Map<String, Object> additionalAttributes) {
        this.additionalAttributes = additionalAttributes;
    }

    public String getStackTrace() {
        return stackTrace;
    }

    public void setStackTrace(String stackTrace) {
        this.stackTrace = stackTrace;
    }
}
