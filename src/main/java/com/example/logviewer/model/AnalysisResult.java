package com.example.logviewer.model;

import java.util.List;

/**
 * Returned by POST /ai/analyze.
 * The frontend stores logsContext and passes it back for follow-up questions via POST /ai/clarify.
 */
public record AnalysisResult(
        List<String> answer,
        String logsContext,
        String date,
        List<String> suggestions
) {}
