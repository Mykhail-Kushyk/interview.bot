package com.ai.interview.bot.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TopicSubtopicsTest {

    @Test
    void forTopicReturnsTheRightListForEachTopic() {
        assertThat(TopicSubtopics.forTopic(Topic.JAVA)).contains("Collections", "Concurrency", "OOP");
        assertThat(TopicSubtopics.forTopic(Topic.SQL)).contains("Joins", "Indexing & Performance");
        assertThat(TopicSubtopics.forTopic(Topic.SYSTEM_DESIGN)).contains("Scalability", "Caching");
    }

    @Test
    void everyTopicHasAtLeastOneSubtopic() {
        for (Topic topic : Topic.values()) {
            assertThat(TopicSubtopics.forTopic(topic)).isNotEmpty();
        }
    }

    /**
     * Documents current behavior: ALL is built with Map.of(), whose immutable map
     * implementation rejects a null key even just for a .get() lookup. Not reachable
     * from any current caller (topic is always set before this is used), but worth
     * knowing if that ever changes.
     */
    @Test
    void forTopicThrowsOnNullTopic() {
        assertThatThrownBy(() -> TopicSubtopics.forTopic(null)).isInstanceOf(NullPointerException.class);
    }
}
