package com.example.logviewer.controller;


import com.example.logviewer.service.AnswerGeneratingService;
import com.example.logviewer.service.LogAnalysisService;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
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

    @PostMapping("/ask")
    public ResponseEntity<List<String>> askAI(@RequestParam(name = "query") String query) {
        return ResponseEntity.ok(answerGeneratingService.answerQuery(query));
    }

    @PostMapping("/analyze")
    public ResponseEntity<List<String>> analyze(@RequestParam(name = "query") String query) {
        return ResponseEntity.ok(logAnalysisService.analyze(query));
    }
}

