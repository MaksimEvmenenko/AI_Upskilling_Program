package com.example.logviewer.service;

import com.azure.ai.openai.OpenAIAsyncClient;
import com.azure.ai.openai.models.ChatCompletions;
import com.azure.ai.openai.models.ChatCompletionsOptions;
import com.azure.ai.openai.models.ChatRequestSystemMessage;
import com.azure.ai.openai.models.ChatRequestUserMessage;
import java.time.LocalDate;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class AnswerGeneratingService {
  private final OpenAIAsyncClient client;
  private final String deploymentOrModelName;

  private static final String SYSTEM_MESSAGE =
      "You are an SRE incident assistant. You analyze structured log records provided as a JSON array.\n" +
      "When answering:\n" +
      "1. Briefly summarize what happened (2-3 sentences).\n" +
      "2. List the key events in chronological order using the log timestamps.\n" +
      "3. Identify the most likely root cause.\n" +
      "4. Suggest concrete next steps or fixes.\n" +
      "Use only the data from the logs provided — do not invent facts.\n" +
      "Format your response with clear sections: **Summary**, **Timeline**, **Root Cause**, **Recommendations**.";

  private static final String DATE_EXTRACTION_PROMPT =
      "You are a date extraction assistant. Today is %s.\n" +
      "Extract the date the user is referring to and return ONLY a date in YYYY-MM-DD format — nothing else, no explanation.\n" +
      "Examples: 'yesterday' → %s, 'today' → %s, 'last Monday' → resolve relative to today.\n" +
      "If no date can be determined, return exactly: UNKNOWN";

  public AnswerGeneratingService(
      OpenAIAsyncClient client,
      @Value("${logviewer.azure-openai.client-azureopenai-deployment-name}") String deploymentOrModelName) {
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

    if (completion == null || completion.getChoices() == null) {
      return List.of();
    }
    return completion.getChoices().stream()
        .map(choice -> choice.getMessage() == null ? null : choice.getMessage().getContent())
        .filter(content -> content != null && !content.isBlank())
        .toList();
  }

  /**
   * Uses AI to extract a date from any natural-language query.
   * Returns the date as YYYY-MM-DD, or "UNKNOWN" if none can be determined.
   * Temperature is set to 0 for deterministic, format-stable output.
   */
  public String extractDate(String query) {
    LocalDate today = LocalDate.now();
    String systemPrompt = String.format(DATE_EXTRACTION_PROMPT,
        today, today.minusDays(1), today);

    ChatCompletions completion = client.getChatCompletions(
        deploymentOrModelName,
        new ChatCompletionsOptions(List.of(
            new ChatRequestSystemMessage(systemPrompt),
            new ChatRequestUserMessage(query)))
            .setTemperature(0.0))
        .block();

    if (completion == null || completion.getChoices() == null || completion.getChoices().isEmpty()) {
      return "UNKNOWN";
    }
    String result = completion.getChoices().get(0).getMessage() != null
        ? completion.getChoices().get(0).getMessage().getContent()
        : null;
    return result != null ? result.trim() : "UNKNOWN";
  }
}
