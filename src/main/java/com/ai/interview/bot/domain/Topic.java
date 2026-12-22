package com.ai.interview.bot.domain;

import java.util.Arrays;
import java.util.Optional;

public enum Topic {
    JAVA("Java"),
    SQL("SQL"),
    SYSTEM_DESIGN("System Design");

    private final String displayName;

    Topic(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static Optional<Topic> fromInput(String input) {
        return Arrays.stream(values())
                .filter(t -> t.displayName.equalsIgnoreCase(input.trim()))
                .findFirst();
    }
}
