package com.example.logviewer.service;

import com.example.logviewer.exception.RecordNotFoundException;
import com.example.logviewer.model.LogRecord;
import com.example.logviewer.repository.LogRecordRepository;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class LogRecordService {

    private static final Set<String> FIXED_FIELDS = Set.of("recordId", "date", "timestamp", "eventDetails", "stackTrace");

    private final LogRecordRepository repository;

    public LogRecordService(LogRecordRepository repository) {
        this.repository = repository;
    }

    public String resolveDate(String input) {
        if (input == null || input.isBlank()) throw new IllegalArgumentException("Date must not be blank.");
        String s = input.trim().toLowerCase();
        if (s.equals("today"))     return LocalDate.now().toString();
        if (s.equals("yesterday")) return LocalDate.now().minusDays(1).toString();
        try {
            return LocalDate.parse(s, DateTimeFormatter.ISO_LOCAL_DATE).toString();
        } catch (DateTimeParseException ignore) {
            throw new IllegalArgumentException("Use 'today', 'yesterday', or YYYY-MM-DD. Got: " + input);
        }
    }

    public List<LogRecord> getRecordsByDate(String dateQuery) {
        String prefix = resolveDate(dateQuery);
        List<LogRecord> result = new ArrayList<>();
        for (Map<String, AttributeValue> item : repository.scanByDate(prefix)) {
            result.add(mapToLogRecord(item));
        }
        return result;
    }

    public LogRecord saveRecord(LogRecord record) {
        if (record.getRecordId() == null || record.getRecordId().isBlank()) {
            record.setRecordId(UUID.randomUUID().toString());
        }
        // date is the PK — required. Derive from timestamp if provided, otherwise use today.
        String date = (record.getTimestamp() != null && record.getTimestamp().length() >= 10)
                ? record.getTimestamp().substring(0, 10)
                : LocalDate.now().toString();

        Map<String, AttributeValue> item = new HashMap<>();
        item.put("recordId", AttributeValue.fromS(record.getRecordId()));  // SK
        item.put("date", AttributeValue.fromS(date));                      // PK

        if (record.getTimestamp() != null && !record.getTimestamp().isBlank()) {
            item.put("timestamp", AttributeValue.fromS(record.getTimestamp()));
        }
        if (record.getEventDetails() != null && !record.getEventDetails().isEmpty()) {
            item.put("eventDetails", AttributeValue.fromM(toAttributeMap(record.getEventDetails())));
        }
        if (record.getAdditionalAttributes() != null) {
            record.getAdditionalAttributes().forEach((k, v) -> item.put(k, toAttributeValue(v)));
        }

        repository.save(item);
        return record;
    }

    private Map<String, AttributeValue> toAttributeMap(Map<String, Object> map) {
        Map<String, AttributeValue> result = new HashMap<>();
        map.forEach((k, v) -> result.put(k, toAttributeValue(v)));
        return result;
    }

    @SuppressWarnings("unchecked")
    private AttributeValue toAttributeValue(Object value) {
        if (value == null) return AttributeValue.fromNul(true);
        if (value instanceof String s) return AttributeValue.fromS(s);
        if (value instanceof Number n) return AttributeValue.fromN(n.toString());
        if (value instanceof Boolean b) return AttributeValue.fromBool(b);
        if (value instanceof Map<?, ?> m) return AttributeValue.fromM(toAttributeMap((Map<String, Object>) m));
        return AttributeValue.fromS(value.toString());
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
        String recordId  = stringOf(item.get("recordId"));
        String timestamp = stringOf(item.get("timestamp"));
        String stackTrace = stringOf(item.get("stackTrace"));
        Map<String, Object> eventDetails = mapOf(item.get("eventDetails"));

        Map<String, Object> additional = new HashMap<>();
        for (Map.Entry<String, AttributeValue> entry : item.entrySet()) {
            if (!FIXED_FIELDS.contains(entry.getKey())) {
                additional.put(entry.getKey(), toObject(entry.getValue()));
            }
        }

        LogRecord record = new LogRecord(recordId, timestamp, eventDetails, additional);
        record.setStackTrace(stackTrace);
        return record;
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
