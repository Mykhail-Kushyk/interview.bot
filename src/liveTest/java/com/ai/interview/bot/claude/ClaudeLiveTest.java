package com.ai.interview.bot.claude;

import com.ai.interview.bot.config.AnthropicModelConfig;
import com.ai.interview.bot.config.ClaudeRetryProperties;
import com.ai.interview.bot.domain.Level;
import com.ai.interview.bot.domain.Topic;
import org.junit.jupiter.api.Test;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.anthropic.api.AnthropicApi;
import org.springframework.ai.chat.client.ChatClient;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Calls the real Claude API, which costs money, so it only runs with ./gradlew liveTest.
 * Checks that Claude still replies in the format the bot expects. Useful after changing a prompt,
 * the model or the Spring AI version.
 */
class ClaudeLiveTest {

    @Test
    void claudeAsksQuestionAndEvaluatesAnswerInTheExpectedFormat() {
        ClaudeService claude = realClaude();

        String question = claude.generateQuestion(Topic.JAVA, "Collections", List.of(), Level.MIDDLE);
        System.out.println("Question: " + question);
        assertThat(question).isNotBlank();

        // EvaluationResult itself rejects a missing verdict and blank or too long feedback
        EvaluationResult result = claude.evaluateAnswer(Topic.JAVA, question, "I don't know", Level.MIDDLE);
        System.out.println("Verdict: " + result.verdict() + "\nFeedback:\n" + result.feedback());
        assertThat(result.verdict()).isNotNull();
    }

    private static ClaudeService realClaude() {
        String apiKey = System.getenv("ANTHROPIC_API_KEY");
        assertThat(apiKey).as("Set ANTHROPIC_API_KEY to run the live test").isNotBlank();

        AnthropicChatModel model = new AnthropicModelConfig().anthropicChatModel(
                AnthropicApi.builder().apiKey(apiKey).build(),
                new ClaudeRetryProperties(3, Duration.ofSeconds(3)));
        return new ClaudeService(ChatClient.builder(model));
    }
}
