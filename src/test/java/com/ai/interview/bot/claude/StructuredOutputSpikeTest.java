package com.ai.interview.bot.claude;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.anthropic.api.AnthropicApi;
import org.springframework.ai.chat.client.ChatClient;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Throwaway spike for the structured-output plan in NEXT_STEPS.md — NOT part of the regular suite.
 * Builds its own AnthropicChatModel directly (no Spring context) so it doesn't need Postgres/Flyway.
 * Run explicitly with a real key:
 *   ANTHROPIC_API_KEY=... ./gradlew test --tests "com.ai.interview.bot.claude.StructuredOutputSpikeTest"
 * Skips itself (rather than failing) if no key is present, so it never breaks a normal build.
 */
class StructuredOutputSpikeTest {

    @Test
    void entityCallReturnsParsedEvaluationResult() {
        String apiKey = System.getenv("ANTHROPIC_API_KEY");
        Assumptions.assumeTrue(apiKey != null && !apiKey.isBlank(), "ANTHROPIC_API_KEY not set — skipping spike");

        AnthropicApi anthropicApi = AnthropicApi.builder().apiKey(apiKey).build();
        AnthropicChatModel chatModel = AnthropicChatModel.builder()
                .anthropicApi(anthropicApi)
                .defaultOptions(AnthropicChatOptions.builder()
                        .model("claude-sonnet-5")
                        .maxTokens(2048)
                        .thinking(AnthropicApi.ThinkingType.DISABLED, null)
                        .build())
                .build();
        ChatClient chatClient = ChatClient.builder(chatModel).build();

        String prompt = """
                You are an experienced IT interviewer and coach.
                Topic: Java
                Candidate level: Middle
                Interview question: What is the difference between HashMap and ConcurrentHashMap?
                Candidate's answer: ConcurrentHashMap is thread safe, HashMap is not. That's basically it, they work the same otherwise.

                Evaluate the answer with the bar appropriate for a Middle developer. Be concise.

                The "feedback" field must contain Telegram HTML-formatted text using these tags only:
                - Section headers: <b>Header</b>
                - Inline code or class names: <code>ClassName</code>
                - Code blocks: <pre><code>code here</code></pre>
                - For angle brackets inside code (generics etc.) use &lt; and &gt;
                - Bullet points: plain dash (-)
                - No markdown, no asterisks, no # headers

                Structure the feedback as:
                <b>Correct</b>
                - what the candidate got right

                <b>Missing / Wrong</b>
                - what was missing or incorrect, with a brief ideal explanation
                """;

        EvaluationResult result = chatClient.prompt().user(prompt).call().entity(EvaluationResult.class);

        System.out.println("=== verdict ===");
        System.out.println(result.verdict());
        System.out.println("=== feedback ===");
        System.out.println(result.feedback());

        assertThat(result.verdict()).isNotNull();
        assertThat(result.feedback()).isNotBlank();
    }
}
