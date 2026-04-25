package com.example.logviewer.service;

import com.example.logviewer.model.LogRecord;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class LogAnalysisService {

    private final LogRecordService logRecordService;
    private final AnswerGeneratingService answerGeneratingService;

    public LogAnalysisService(LogRecordService logRecordService,
                              AnswerGeneratingService answerGeneratingService) {
        this.logRecordService = logRecordService;
        this.answerGeneratingService = answerGeneratingService;
    }

    public List<String> analyze(String query) {
        // Step 1 — AI resolves any natural-language date to YYYY-MM-DD
        String date = answerGeneratingService.extractDate(query);

        if ("UNKNOWN".equals(date) || !date.matches("\\d{4}-\\d{2}-\\d{2}")) {
            return List.of("Could not determine a date from your query. " +
                    "Try 'yesterday', 'today', or a date like 2026-04-15.");
        }

        // Step 2 — Fetch matching logs from DynamoDB
        List<LogRecord> logs = logRecordService.getRecordsByDate(date);

        if (logs.isEmpty()) {
            return List.of("No log records found for " + date + ".");
        }

        // Step 3 — Send logs to AI and return the analysis
        String logsText = logs.stream()
                .map(r -> "recordId=" + r.getRecordId()
                        + " timestamp=" + r.getTimestamp()
                        + " eventDetails=" + r.getEventDetails()
                        + " extra=" + r.getAdditionalAttributes())
                .collect(Collectors.joining("\n"));

        String prompt = "User question: " + query + "\n\nLogs for " + date + ":\n" + logsText;
        return answerGeneratingService.answerQuery(prompt);
    }
}

