package com.example.logviewer.controller;

import com.example.logviewer.model.AnalysisResult;
import com.example.logviewer.service.AnswerGeneratingService;
import com.example.logviewer.service.LogAnalysisService;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/ai")
public class AIController {
    private final AnswerGeneratingService answerGeneratingService;
    private final LogAnalysisService logAnalysisService;

    @Autowired
    public AIController(AnswerGeneratingService answerGeneratingService,
                        LogAnalysisService logAnalysisService) {
        this.answerGeneratingService = answerGeneratingService;
        this.logAnalysisService = logAnalysisService;
    }

    /** General-purpose AI question. */
    @PostMapping("/ask")
    public ResponseEntity<List<String>> askAI(@RequestParam(name = "query") String query) {
        return ResponseEntity.ok(answerGeneratingService.answerQuery(query));
    }

    /**
     * First turn: user asks about a date.
     * Returns { answer, logsContext, date } — frontend stores logsContext for follow-ups.
     */
    @PostMapping("/analyze")
    public ResponseEntity<AnalysisResult> analyze(@RequestParam(name = "query") String query) {
        return ResponseEntity.ok(logAnalysisService.analyze(query));
    }

    /**
     * Follow-up turns: user asks a clarification question.
     * Frontend passes the logsContext from the previous analyze response in the request body.
     * No DynamoDB call needed — AI answers purely from the stored context.
     */
    @PostMapping("/clarify")
    public ResponseEntity<List<String>> clarify(
            @RequestParam(name = "query") String query,
            @RequestBody String logsContext) {
        String prompt = "Logs context:\n" + logsContext + "\n\nFollow-up question: " + query;
        return ResponseEntity.ok(answerGeneratingService.answerQuery(prompt));
    }
}

