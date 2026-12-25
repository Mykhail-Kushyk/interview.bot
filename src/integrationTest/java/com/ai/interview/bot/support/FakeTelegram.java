package com.ai.interview.bot.support;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.matching.UrlPattern;
import com.github.tomakehurst.wiremock.stubbing.Scenario;

import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.jsonResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.matching;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;

/** A local HTTP server that plays the role of Telegram and remembers what the bot sent. */
public class FakeTelegram {

    private static final UrlPattern SEND_MESSAGE = urlEqualTo("/bottest-token/sendmessage");
    private static final UrlPattern GET_UPDATES = urlEqualTo("/bottest-token/getupdates");
    private static final UrlPattern DELETE_WEBHOOK = urlEqualTo("/bottest-token/deleteWebhook");

    private final ObjectMapper json = new ObjectMapper();
    private final WireMockServer server = new WireMockServer(wireMockConfig().dynamicPort());

    public void start() {
        server.start();
        reset(); // with polling on, the bot calls Telegram while the app is still starting
    }

    /** The bot appends its token and the method name to this, as with the real Telegram URL. */
    public String baseUrl() {
        return server.baseUrl() + "/bot";
    }

    /** Forgets earlier requests. Accepts every message except those over Telegram's length limit. */
    public void reset() {
        server.resetAll();
        server.stubFor(post(DELETE_WEBHOOK).willReturn(okJson("""
                {"ok": true, "result": true}
                """)));
        // No new messages. The delay keeps a polling bot from asking non-stop.
        server.stubFor(post(GET_UPDATES).willReturn(okJson("""
                {"ok": true, "result": []}
                """).withFixedDelay(200)));
        server.stubFor(post(SEND_MESSAGE).willReturn(okJson("""
                {"ok": true, "result": {"message_id": 1, "date": 1, "chat": {"id": 1, "type": "private"}}}
                """)));
        // Added last, so WireMock checks it first
        server.stubFor(post(SEND_MESSAGE)
                .withRequestBody(matchingJsonPath("$.text", matching("(?s).{4097,}")))
                .willReturn(jsonResponse("""
                        {"ok": false, "error_code": 400, "description": "Bad Request: message is too long"}
                        """, 400)));
    }

    /** The next time the bot asks for new messages, it gets this one. */
    public void hasMessageWaiting(String text) {
        server.stubFor(post(GET_UPDATES)
                .inScenario("polling")
                .whenScenarioStateIs(Scenario.STARTED)
                .willSetStateTo("delivered")
                .willReturn(okJson("""
                        {"ok": true, "result": [{"update_id": 1, "message": {
                          "message_id": 1, "date": 1, "chat": {"id": 1, "type": "private"}, "text": "%s"}}]}
                        """.formatted(text))));
    }

    /** Rejects HTML messages, as Telegram does when a tag is broken. Plain text still works. */
    public void rejectsHtml() {
        server.stubFor(post(SEND_MESSAGE)
                .withRequestBody(matchingJsonPath("$.parse_mode", equalTo("HTML")))
                .willReturn(jsonResponse("""
                        {"ok": false, "error_code": 400, "description": "Bad Request: can't parse entities"}
                        """, 400)));
    }

    /** Texts of the messages the user received since the last reset, oldest first. */
    public List<String> sentTexts() {
        return server.getAllServeEvents().reversed().stream() // WireMock lists newest first
                .filter(event -> event.getRequest().getUrl().equals(SEND_MESSAGE.getExpected()))
                .filter(event -> event.getResponse().getStatus() == 200)
                .map(event -> textOf(event.getRequest().getBodyAsString()))
                .toList();
    }

    private String textOf(String body) {
        try {
            return json.readTree(body).required("text").asText();
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Bot sent invalid JSON to Telegram: " + body, e);
        }
    }
}
