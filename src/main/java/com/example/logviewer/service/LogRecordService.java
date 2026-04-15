package com.example.logviewer.service;

import com.example.logviewer.exception.RecordNotFoundException;
import com.example.logviewer.model.LogRecord;
import com.example.logviewer.repository.LogRecordRepository;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

@Service
public class LogRecordService {

    private static final Set<String> FIXED_FIELDS = Set.of("recordId", "timestamp", "eventDetails");

    private final LogRecordRepository repository;

    public LogRecordService(LogRecordRepository repository) {
        this.repository = repository;
    }

    public LogRecord getRecord(String recordId) {
        if (recordId == null || recordId.isBlank()) {
            throw new IllegalArgumentException("Record ID must not be blank.");
        }

        Map<String, AttributeValue> item = repository.findByRecordId(recordId.trim());

        if (item == null || item.isEmpty()) {
            throw new RecordNotFoundException(recordId.trim());
        }

        return mapToLogRecord(item);
    }

    private LogRecord mapToLogRecord(Map<String, AttributeValue> item) {
        String recordId = stringOf(item.get("recordId"));
        String timestamp = stringOf(item.get("timestamp"));
        Map<String, Object> eventDetails = mapOf(item.get("eventDetails"));

        Map<String, Object> additional = new HashMap<>();
        for (Map.Entry<String, AttributeValue> entry : item.entrySet()) {
            if (!FIXED_FIELDS.contains(entry.getKey())) {
                additional.put(entry.getKey(), toObject(entry.getValue()));
            }
        }

        return new LogRecord(recordId, timestamp, eventDetails, additional);
    }

    private String stringOf(AttributeValue av) {
        if (av == null) return null;
        return av.s();
    }

    private Map<String, Object> mapOf(AttributeValue av) {
        if (av == null || av.m() == null) return Map.of();
        Map<String, Object> result = new HashMap<>();
        for (Map.Entry<String, AttributeValue> entry : av.m().entrySet()) {
            result.put(entry.getKey(), toObject(entry.getValue()));
        }
        return result;
    }

    private Object toObject(AttributeValue av) {
        if (av == null) return null;
        if (av.s() != null) return av.s();
        if (av.n() != null) return av.n();
        if (av.bool() != null) return av.bool();
        if (av.hasM()) return mapOf(av);
        if (av.hasSs()) return av.ss();
        if (av.hasNs()) return av.ns();
        if (av.hasL()) {
            return av.l().stream().map(this::toObject).toList();
        }
        return av.toString();
    }
}
