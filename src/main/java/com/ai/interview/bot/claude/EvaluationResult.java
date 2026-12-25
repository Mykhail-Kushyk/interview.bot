package com.ai.interview.bot.claude;

import com.ai.interview.bot.domain.Verdict;

public record EvaluationResult(String feedback, Verdict verdict) {

    public EvaluationResult {
        if (feedback == null || feedback.isBlank()) {
            throw new IllegalStateException("Claude returned an evaluation without feedback");
        }
        if (verdict == null) {
            throw new IllegalStateException("Claude returned an evaluation without a verdict");
        }
    }
}
