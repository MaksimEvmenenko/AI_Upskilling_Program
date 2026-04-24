package com.example.logviewer;

import com.example.logviewer.service.LogRecordService;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import org.springframework.context.annotation.PropertySource;

@SpringBootApplication
@PropertySource("classpath:/config/application.properties")
public class LogviewerApplication {

    private final LogRecordService logRecordService;

    public LogviewerApplication(LogRecordService logRecordService) {
        this.logRecordService = logRecordService;
    }

    public static void main(String[] args) {
        SpringApplication.run(LogviewerApplication.class, args);
    }
}
