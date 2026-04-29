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
      "You are a date extraction assistant. Today is %s (yesterday was %s).\n" +
      "Your ONLY job: find any time reference in the user's message and return a YYYY-MM-DD date.\n" +
      "Rules:\n" +
      "- Return ONLY the date string, nothing else.\n" +
      "- The date word may be anywhere in the sentence — extract it even from questions.\n" +
      "- 'today' or 'now' → %s\n" +
      "- 'yesterday' → %s\n" +
      "- Relative: 'last Monday', '3 days ago', 'this week' → resolve relative to today.\n" +
      "- Absolute: '2026-04-15', 'April 15' → return that date.\n" +
      "- If NO time reference exists at all, return exactly: UNKNOWN\n" +
      "Examples:\n" +
      "  'anything unusual today?' → %s\n" +
      "  'what happened yesterday?' → %s\n" +
      "  'show errors on 2026-04-15' → 2026-04-15\n" +
      "  'tell me a joke' → UNKNOWN";

  private static final String SUGGESTIONS_PROMPT =
      "You are an SRE assistant. Given these log records, generate exactly 3 short follow-up questions " +
      "an engineer might ask next. Return ONLY the 3 questions, one per line, no numbering, no explanation.";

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
        today,                    // "Today is %s"
        today.minusDays(1),       // "(yesterday was %s)"
        today,                    // "'today' or 'now' → %s"
        today.minusDays(1),       // "'yesterday' → %s"
        today,                    // "anything unusual today?' → %s"
        today.minusDays(1));      // "what happened yesterday?' → %s"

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

  /**
   * Generates 3 short follow-up question suggestions based on the fetched logs.
   * Returns an empty list on any failure so the UI degrades gracefully.
   */
  public List<String> suggestFollowUps(String logsContext, String date) {
    try {
      String userMsg = "Logs for " + date + ":\n" + logsContext;
      ChatCompletions completion = client.getChatCompletions(
          deploymentOrModelName,
          new ChatCompletionsOptions(List.of(
              new ChatRequestSystemMessage(SUGGESTIONS_PROMPT),
              new ChatRequestUserMessage(userMsg)))
              .setTemperature(0.7)
              .setMaxTokens(120))
          .block();

      if (completion == null || completion.getChoices() == null || completion.getChoices().isEmpty()) {
        return List.of();
      }
      String content = completion.getChoices().get(0).getMessage() != null
          ? completion.getChoices().get(0).getMessage().getContent() : "";
      if (content == null || content.isBlank()) return List.of();

      return java.util.Arrays.stream(content.split("\n"))
          .map(String::trim)
          .filter(s -> !s.isBlank())
          .limit(3)
          .toList();
    } catch (Exception e) {
      return List.of();
    }
  }
}
