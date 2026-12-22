package com.ai.interview.bot.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TopicTest {

    @Test
    void fromInputMatchesExactDisplayName() {
        assertThat(Topic.fromInput("Java")).contains(Topic.JAVA);
        assertThat(Topic.fromInput("SQL")).contains(Topic.SQL);
        assertThat(Topic.fromInput("System Design")).contains(Topic.SYSTEM_DESIGN);
    }

    @Test
    void fromInputIsCaseInsensitive() {
        assertThat(Topic.fromInput("java")).contains(Topic.JAVA);
        assertThat(Topic.fromInput("JAVA")).contains(Topic.JAVA);
        assertThat(Topic.fromInput("jAvA")).contains(Topic.JAVA);
    }

    @Test
    void fromInputTrimsSurroundingWhitespace() {
        assertThat(Topic.fromInput("  Java  ")).contains(Topic.JAVA);
    }

    @Test
    void fromInputDoesNotMatchEnumNameWhenItDiffersFromDisplayName() {
        // SYSTEM_DESIGN's display name is "System Design" — the enum constant name itself shouldn't match.
        assertThat(Topic.fromInput("SYSTEM_DESIGN")).isEmpty();
    }

    @Test
    void fromInputReturnsEmptyForUnknownText() {
        assertThat(Topic.fromInput("Python")).isEmpty();
    }

    @Test
    void fromInputReturnsEmptyForBlankString() {
        assertThat(Topic.fromInput("")).isEmpty();
        assertThat(Topic.fromInput("   ")).isEmpty();
    }

    /**
     * Documents current behavior rather than asserting it's desirable: fromInput calls
     * input.trim() with no null-check. Every current caller only reaches this after
     * BotDispatcher's update.getMessage().hasText() guard, so null never reaches it in
     * practice today — but the enum's own contract doesn't protect against it.
     */
    @Test
    void fromInputThrowsOnNullInput() {
        assertThatThrownBy(() -> Topic.fromInput(null)).isInstanceOf(NullPointerException.class);
    }
}
