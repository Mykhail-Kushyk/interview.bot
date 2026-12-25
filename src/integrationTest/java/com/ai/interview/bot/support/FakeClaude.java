package com.ai.interview.bot.support;

import com.ai.interview.bot.claude.GeneratedQuestion;
import com.ai.interview.bot.domain.Verdict;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.stubbing.Scenario;

import java.util.List;
import java.util.Map;

import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.jsonResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;

/** A local HTTP server that plays the role of the Claude API and returns prepared answers. */
public class FakeClaude {

    private static final String MESSAGES_URL = "/v1/messages";
    // Both kinds of request go to the same URL, so they are told apart by a phrase from the prompt.
    private static final String GENERATE_PROMPT = "Generate one practical interview question";
    private static final String EVALUATE_PROMPT = "Evaluate the answer";

    private final ObjectMapper json = new ObjectMapper();
    // HTTP/2 is off because Java's HTTP client tries to upgrade plain http:// and WireMock drops the connection
    private final WireMockServer server = new WireMockServer(
            wireMockConfig().dynamicPort().http2PlainDisabled(true));

    public void start() {
        server.start();
    }

    public String baseUrl() {
        return server.baseUrl();
    }

    public void reset() {
        server.resetAll();
    }

    /** First request gets the first question, second request the second one, and so on. */
    public void willAskQuestions(String... questions) {
        String state = Scenario.STARTED;
        for (int i = 0; i < questions.length; i++) {
            String nextState = "asked-" + (i + 1);
            server.stubFor(post(MESSAGES_URL)
                    .withRequestBody(containing(GENERATE_PROMPT))
                    .inScenario("questions")
                    .whenScenarioStateIs(state)
                    .willSetStateTo(nextState)
                    .willReturn(okJson(claudeResponse(new GeneratedQuestion(questions[i])))));
            state = nextState;
        }
    }

    public void willEvaluateAs(Verdict verdict, String feedback) {
        stubEvaluation(Map.of("feedback", feedback, "verdict", verdict));
    }

    /** Claude ignores the requested format and leaves the verdict out. */
    public void willEvaluateWithoutVerdict(String feedback) {
        stubEvaluation(Map.of("feedback", feedback));
    }

    /** Every request fails the way it does when Claude is overloaded. */
    public void isDown() {
        server.stubFor(post(MESSAGES_URL)
                .atPriority(1) // wins over the prepared answers
                .willReturn(jsonResponse("""
                        {"type": "error", "error": {"type": "overloaded_error", "message": "Overloaded"}}
                        """, 529)));
    }

    /** The next request gets no answer for a long time; requests after it are answered normally. */
    public void hangsOnce() {
        server.stubFor(post(MESSAGES_URL)
                .atPriority(1)
                .inScenario("hang")
                .whenScenarioStateIs(Scenario.STARTED)
                .willSetStateTo("recovered")
                .willReturn(okJson("{}").withFixedDelay(60_000)));
    }

    private void stubEvaluation(Object structuredOutput) {
        server.stubFor(post(MESSAGES_URL)
                .withRequestBody(containing(EVALUATE_PROMPT))
                .willReturn(okJson(claudeResponse(structuredOutput))));
    }

    /** Raw bodies of the "generate a question" requests the bot sent, oldest first. */
    public List<String> questionRequests() {
        return requestsContaining(GENERATE_PROMPT);
    }

    /** Raw bodies of the "evaluate this answer" requests the bot sent, oldest first. */
    public List<String> evaluationRequests() {
        return requestsContaining(EVALUATE_PROMPT);
    }

    private List<String> requestsContaining(String phrase) {
        return server.findAll(postRequestedFor(urlEqualTo(MESSAGES_URL)).withRequestBody(containing(phrase)))
                .stream()
                .map(request -> request.getBodyAsString())
                .toList();
    }

    /** Claude's normal response envelope, with our structured output as JSON text inside it. */
    private String claudeResponse(Object structuredOutput) {
        try {
            return json.writeValueAsString(Map.of(
                    "id", "msg_test",
                    "type", "message",
                    "role", "assistant",
                    "model", "claude-sonnet-5",
                    "content", List.of(Map.of("type", "text", "text", json.writeValueAsString(structuredOutput))),
                    "stop_reason", "end_turn",
                    "usage", Map.of("input_tokens", 1, "output_tokens", 1)));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}
