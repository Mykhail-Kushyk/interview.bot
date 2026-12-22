package com.ai.interview.bot.claude;

public record GeneratedQuestion(String question) {

    public GeneratedQuestion {
        if (question == null || question.isBlank()) {
            throw new IllegalStateException("Claude returned an empty question");
        }
    }
}
