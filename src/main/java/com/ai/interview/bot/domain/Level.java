package com.ai.interview.bot.domain;

import java.util.Arrays;
import java.util.Optional;

public enum Level {
    JUNIOR("Junior"),
    MIDDLE("Middle"),
    SENIOR("Senior");

    private final String displayName;

    Level(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static Optional<Level> fromInput(String input) {
        return Arrays.stream(values())
                .filter(l -> l.displayName.equalsIgnoreCase(input.trim()))
                .findFirst();
    }
}
