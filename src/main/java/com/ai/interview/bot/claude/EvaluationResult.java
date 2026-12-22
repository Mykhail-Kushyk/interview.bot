package com.ai.interview.bot.claude;

import com.ai.interview.bot.domain.Verdict;

public record EvaluationResult(String feedback, Verdict verdict) {
}
