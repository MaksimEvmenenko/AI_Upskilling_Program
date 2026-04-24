package com.example.logviewer.repository;

import com.example.logviewer.exception.DynamoConnectionException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ScanRequest;
import software.amazon.awssdk.services.dynamodb.model.ScanResponse;

import java.util.List;
import java.util.Map;

@Repository
public class LogRecordRepository {

    private final DynamoDbClient dynamoDbClient;

    @Value("${dynamodb.table-name}")
    private String tableName;

    public LogRecordRepository(DynamoDbClient dynamoDbClient) {
        this.dynamoDbClient = dynamoDbClient;
    }

    public void save(Map<String, AttributeValue> item) {
        try {
            PutItemRequest request = PutItemRequest.builder()
                    .tableName(tableName)
                    .item(item)
                    .build();
            dynamoDbClient.putItem(request);
        } catch (DynamoDbException e) {
            throw new DynamoConnectionException(
                    "Failed to save item to DynamoDB table '" + tableName + "': " + e.getMessage(), e);
        } catch (Exception e) {
            throw new DynamoConnectionException(
                    "Unexpected error while saving to DynamoDB: " + e.getMessage(), e);
        }
    }

    public List<Map<String, AttributeValue>> scanByDate(String datePrefix) {
        try {
            ScanRequest request = ScanRequest.builder()
                    .tableName(tableName)
                    .filterExpression("begins_with(#ts, :prefix)")
                    .expressionAttributeNames(Map.of("#ts", "timestamp"))
                    .expressionAttributeValues(Map.of(":prefix", AttributeValue.fromS(datePrefix)))
                    .build();
            ScanResponse response = dynamoDbClient.scan(request);
            return response.items();
        } catch (DynamoDbException e) {
            throw new DynamoConnectionException("Failed to scan by date: " + e.getMessage(), e);
        } catch (Exception e) {
            throw new DynamoConnectionException("Unexpected error scanning DynamoDB: " + e.getMessage(), e);
        }
    }

    public Map<String, AttributeValue> findByRecordId(String recordId) {
        try {
            GetItemRequest request = GetItemRequest.builder()
                    .tableName(tableName)
                    .key(Map.of("recordId", AttributeValue.fromS(recordId)))
                    .build();

            GetItemResponse response = dynamoDbClient.getItem(request);
            return response.hasItem() ? response.item() : null;
        } catch (DynamoDbException e) {
            throw new DynamoConnectionException(
                    "Failed to connect to DynamoDB at table '" + tableName + "': " + e.getMessage(), e);
        } catch (Exception e) {
            throw new DynamoConnectionException(
                    "Unexpected error while accessing DynamoDB: " + e.getMessage(), e);
        }
    }
}
