package com.ai.interview.bot.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LevelTest {

    @Test
    void fromInputMatchesExactDisplayName() {
        assertThat(Level.fromInput("Junior")).contains(Level.JUNIOR);
        assertThat(Level.fromInput("Middle")).contains(Level.MIDDLE);
        assertThat(Level.fromInput("Senior")).contains(Level.SENIOR);
    }

    @Test
    void fromInputIsCaseInsensitive() {
        assertThat(Level.fromInput("middle")).contains(Level.MIDDLE);
        assertThat(Level.fromInput("MIDDLE")).contains(Level.MIDDLE);
    }

    @Test
    void fromInputTrimsSurroundingWhitespace() {
        assertThat(Level.fromInput("  Middle  ")).contains(Level.MIDDLE);
    }

    @Test
    void fromInputReturnsEmptyForUnknownText() {
        assertThat(Level.fromInput("Expert")).isEmpty();
    }

    @Test
    void fromInputReturnsEmptyForBlankString() {
        assertThat(Level.fromInput("")).isEmpty();
    }

    /** Same shape as Topic.fromInput — documents current behavior, not a desired one. */
    @Test
    void fromInputThrowsOnNullInput() {
        assertThatThrownBy(() -> Level.fromInput(null)).isInstanceOf(NullPointerException.class);
    }
}
