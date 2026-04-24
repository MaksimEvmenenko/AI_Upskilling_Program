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
        String dateToken = extractDateToken(query);
        List<LogRecord> logs = logRecordService.getRecordsByDate(dateToken);

        if (logs.isEmpty()) {
            return List.of("No log records found for " + logRecordService.resolveDate(dateToken) + ".");
        }

        String logsText = logs.stream()
                .map(r -> "recordId=" + r.getRecordId()
                        + " timestamp=" + r.getTimestamp()
                        + " eventDetails=" + r.getEventDetails()
                        + " extra=" + r.getAdditionalAttributes())
                .collect(Collectors.joining("\n"));

        String prompt = "User question: " + query + "\n\nLogs:\n" + logsText;
        return answerGeneratingService.answerQuery(prompt);
    }

    private String extractDateToken(String query) {
        if (query == null || query.isBlank()) return "";
        for (String token : query.trim().split("\\s+")) {
            String t = token.toLowerCase().replaceAll("[?,!.]", "");
            if (t.equals("today") || t.equals("yesterday") || t.matches("\\d{4}-\\d{2}-\\d{2}")) {
                return t;
            }
        }
        String[] parts = query.trim().split("\\s+");
        return parts[parts.length - 1].replaceAll("[?,!.]", "");
    }
}

