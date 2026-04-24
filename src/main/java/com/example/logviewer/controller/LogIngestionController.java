package com.example.logviewer.controller;

import com.example.logviewer.model.LogRecord;
import com.example.logviewer.service.LogRecordService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/logs")
public class LogIngestionController {

    private final LogRecordService logRecordService;

    public LogIngestionController(LogRecordService logRecordService) {
        this.logRecordService = logRecordService;
    }

    @PostMapping
    public ResponseEntity<LogRecord> ingestLog(@RequestBody LogRecord record) {
        LogRecord saved = logRecordService.saveRecord(record);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }
}

