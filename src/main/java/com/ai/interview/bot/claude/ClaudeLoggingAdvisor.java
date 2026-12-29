package com.ai.interview.bot.claude;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.metadata.Usage;

import java.time.Duration;
import java.time.Instant;

/** Spring AI runs this around every call to Claude. Logs how long the call took and its tokens. */
@Slf4j
public class ClaudeLoggingAdvisor implements CallAdvisor {

    /** Name of the parameter that says what a call is for. */
    public static final String PURPOSE = "purpose";

    @Override
    public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
        Instant start = Instant.now();
        ChatClientResponse response = chain.nextCall(request); // the actual call to Claude
        long ms = Duration.between(start, Instant.now()).toMillis();

        Usage tokens = response.chatResponse().getMetadata().getUsage();
        log.info("Claude call: purpose={}, {} ms, tokens in={} out={}",
                request.context().get(PURPOSE), ms, tokens.getPromptTokens(), tokens.getCompletionTokens());
        return response;
    }

    @Override
    public String getName() {
        return "ClaudeLoggingAdvisor";
    }

    @Override
    public int getOrder() {
        return 0; // the only advisor, so its position doesn't matter
    }
}
