package com.example.logviewer.service;

import com.azure.ai.openai.OpenAIAsyncClient;
import com.azure.ai.openai.models.ChatCompletions;
import com.azure.ai.openai.models.ChatCompletionsOptions;
import com.azure.ai.openai.models.ChatRequestSystemMessage;
import com.azure.ai.openai.models.ChatRequestUserMessage;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class AnswerGeneratingService {
  private final OpenAIAsyncClient client;
  private final String deploymentOrModelName;

  private static final String SYSTEM_MESSAGE =
      "You are log viewer assistant that helps to analyze logs and provide insights based on them. You have no knowledge about the world outside of the logs provided to you.";

  public AnswerGeneratingService(
      OpenAIAsyncClient client,
      @Value("${client-azureopenai-deployment-name}") String deploymentOrModelName) {
    this.client = client;
    this.deploymentOrModelName = deploymentOrModelName;
  }

  public List<String> answerQuery(String query) {
    ChatCompletions completion =
        client
            .getChatCompletions(
                deploymentOrModelName,
                new ChatCompletionsOptions(
                    List.of(
                        new ChatRequestSystemMessage(SYSTEM_MESSAGE),
                        new ChatRequestUserMessage(query))))
            .block();

    return completion.getChoices().stream()
        .map(choice -> choice.getMessage() == null ? null : choice.getMessage().getContent())
        .filter(content -> content != null && !content.isBlank())
        .toList();
  }
}
