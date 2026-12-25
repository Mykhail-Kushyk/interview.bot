package com.ai.interview.bot.support;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.matching.UrlPattern;

import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;

/** A local HTTP server that plays the role of Telegram and remembers what the bot sent. */
public class FakeTelegram {

    private static final UrlPattern SEND_MESSAGE = urlEqualTo("/bottest-token/sendmessage");

    private final ObjectMapper json = new ObjectMapper();
    private final WireMockServer server = new WireMockServer(wireMockConfig().dynamicPort());

    public void start() {
        server.start();
    }

    /** The bot appends its token and the method name to this, as with the real Telegram URL. */
    public String baseUrl() {
        return server.baseUrl() + "/bot";
    }

    /** Forgets earlier requests and goes back to accepting every message. */
    public void reset() {
        server.resetAll();
        server.stubFor(post(SEND_MESSAGE).willReturn(okJson("""
                {"ok": true, "result": {"message_id": 1, "date": 1, "chat": {"id": 1, "type": "private"}}}
                """)));
    }

    /** Texts of all messages the bot sent since the last reset, oldest first. */
    public List<String> sentTexts() {
        return server.findAll(postRequestedFor(SEND_MESSAGE)).stream()
                .map(request -> textOf(request.getBodyAsString()))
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
