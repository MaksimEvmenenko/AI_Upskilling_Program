package com.example.logviewer;

import com.example.logviewer.exception.DynamoConnectionException;
import com.example.logviewer.exception.RecordNotFoundException;
import com.example.logviewer.model.LogRecord;
import com.example.logviewer.service.LogRecordService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.Map;
import java.util.Scanner;

@SpringBootApplication
public class LogviewerApplication implements CommandLineRunner {

    private final LogRecordService logRecordService;

    public LogviewerApplication(LogRecordService logRecordService) {
        this.logRecordService = logRecordService;
    }

    public static void main(String[] args) {
        SpringApplication.run(LogviewerApplication.class, args);
    }

    @Override
    public void run(String... args) {
        try {
            String recordId;
            if (args.length > 0 && !args[0].isBlank()) {
                recordId = args[0].trim();
            } else {
                System.out.print("Enter record ID: ");
                try (Scanner scanner = new Scanner(System.in)) {
                    recordId = scanner.nextLine().trim();
                }
            }

            LogRecord record = logRecordService.getRecord(recordId);
            printRecord(record);

        } catch (RecordNotFoundException e) {
            System.err.println("ERROR: " + e.getMessage());
            System.exit(1);
        } catch (DynamoConnectionException e) {
            System.err.println("ERROR: Could not connect to DynamoDB. " + e.getMessage());
            System.exit(2);
        } catch (IllegalArgumentException e) {
            System.err.println("ERROR: Invalid input — " + e.getMessage());
            System.exit(3);
        } catch (Exception e) {
            System.err.println("ERROR: An unexpected error occurred — " + e.getMessage());
            System.exit(99);
        }
    }

    private void printRecord(LogRecord record) {
        System.out.println("=== Log Record ===");
        System.out.println("Record ID : " + record.getRecordId());
        System.out.println("Timestamp : " + record.getTimestamp());

        System.out.println("Event Details:");
        if (record.getEventDetails() == null || record.getEventDetails().isEmpty()) {
            System.out.println("  (none)");
        } else {
            printMap(record.getEventDetails(), "  ");
        }

        System.out.println("Additional Attributes:");
        if (record.getAdditionalAttributes() == null || record.getAdditionalAttributes().isEmpty()) {
            System.out.println("  (none)");
        } else {
            printMap(record.getAdditionalAttributes(), "  ");
        }
    }

    @SuppressWarnings("unchecked")
    private void printMap(Map<String, Object> map, String indent) {
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            Object value = entry.getValue();
            if (value instanceof Map) {
                System.out.println(indent + entry.getKey() + ":");
                printMap((Map<String, Object>) value, indent + "  ");
            } else {
                System.out.println(indent + entry.getKey() + " : " + value);
            }
        }
    }
}
