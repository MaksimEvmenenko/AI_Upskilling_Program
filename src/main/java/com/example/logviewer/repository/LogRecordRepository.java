package com.example.logviewer.repository;

import com.example.logviewer.exception.DynamoConnectionException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;

import java.util.Map;

@Repository
public class LogRecordRepository {

    private final DynamoDbClient dynamoDbClient;

    @Value("${dynamodb.table-name}")
    private String tableName;

    public LogRecordRepository(DynamoDbClient dynamoDbClient) {
        this.dynamoDbClient = dynamoDbClient;
    }

    /**
     * Fetches a raw DynamoDB item by recordId.
     * Returns null if the item does not exist.
     * Throws DynamoConnectionException for SDK-level failures.
     */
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
