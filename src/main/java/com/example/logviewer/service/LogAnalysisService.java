package com.example.logviewer.service;

import com.example.logviewer.model.AnalysisResult;
import com.example.logviewer.model.LogRecord;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class LogAnalysisService {

    private final LogRecordService logRecordService;
    private final AnswerGeneratingService answerGeneratingService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public LogAnalysisService(LogRecordService logRecordService,
                              AnswerGeneratingService answerGeneratingService) {
        this.logRecordService = logRecordService;
        this.answerGeneratingService = answerGeneratingService;
    }

    /**
     * Full flow: extract date → fetch logs → AI analysis.
     * Returns the answer + raw logsContext so the frontend can pass it back for follow-ups.
     */
    public AnalysisResult analyze(String query) {
        // Step 1 — AI resolves any natural-language date to YYYY-MM-DD
        String date = answerGeneratingService.extractDate(query);

        if ("UNKNOWN".equals(date) || !date.matches("\\d{4}-\\d{2}-\\d{2}")) {
            return new AnalysisResult(
                    List.of("Could not determine a date from your query. " +
                            "Try 'yesterday', 'today', or a date like 2026-04-15."),
                    null, null, null);
        }

        // Step 2 — Fetch matching logs from DynamoDB
        List<LogRecord> logs = logRecordService.getRecordsByDate(date);

        if (logs.isEmpty()) {
            return new AnalysisResult(
                    List.of("No log records found for " + date + "."),
                    null, date, null);
        }

        // Step 3 — Serialize logs as a clean JSON array
        String logsContext = toJsonArray(logs, date);

        // Step 4 — Send to AI and return analysis (logs are in logsContext for the frontend to render separately)
        String prompt = "User question: " + query + "\n\nLogs for " + date + ":\n" + logsContext;
        List<String> answer = answerGeneratingService.answerQuery(prompt);

        // Step 5 — Generate 3 short follow-up suggestion questions
        List<String> suggestions = answerGeneratingService.suggestFollowUps(logsContext, date);

        return new AnalysisResult(answer, logsContext, date, suggestions);
    }

    /** Converts a list of LogRecords to a pretty-printed JSON array string. */
    private String toJsonArray(List<LogRecord> logs, String date) {
        List<Map<String, Object>> items = logs.stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("recordId", r.getRecordId());
            m.put("date", date);
            m.put("timestamp", r.getTimestamp());
            m.put("eventDetails", r.getEventDetails());
            if (r.getStackTrace() != null && !r.getStackTrace().isBlank()) {
                m.put("stackTrace", r.getStackTrace());
            }
            if (r.getAdditionalAttributes() != null && !r.getAdditionalAttributes().isEmpty()) {
                m.put("additionalAttributes", r.getAdditionalAttributes());
            }
            return m;
        }).collect(Collectors.toList());

        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(items);
        } catch (JsonProcessingException e) {
            // fallback to plain text if serialisation fails
            return logs.stream()
                    .map(r -> "recordId=" + r.getRecordId() + " timestamp=" + r.getTimestamp()
                            + " eventDetails=" + r.getEventDetails())
                    .collect(Collectors.joining("\n"));
        }
    }
}
