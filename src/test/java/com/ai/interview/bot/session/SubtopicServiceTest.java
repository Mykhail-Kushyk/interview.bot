package com.ai.interview.bot.session;

import com.ai.interview.bot.domain.AnswerRecord;
import com.ai.interview.bot.domain.Topic;
import com.ai.interview.bot.domain.TopicSubtopics;
import com.ai.interview.bot.domain.Verdict;
import com.ai.interview.bot.repository.AnswerRecordRepository;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SubtopicServiceTest {

    private final AnswerRecordRepository repository = mock(AnswerRecordRepository.class);
    private final SubtopicService service = new SubtopicService(repository);

    @Test
    void nextSubtopicWithNoHistoryReturnsAnUncoveredSubtopic() {
        when(repository.findByChatIdAndTopic(1L, Topic.JAVA)).thenReturn(List.of());

        String result = service.nextSubtopic(1L, Topic.JAVA);

        assertThat(TopicSubtopics.forTopic(Topic.JAVA)).contains(result);
    }

    @Test
    void nextSubtopicNeverReturnsACoveredSubtopicWhileUncoveredOnesRemain() {
        List<String> covered = List.of("Collections", "Concurrency");
        List<AnswerRecord> history = covered.stream()
                .map(s -> new AnswerRecord(1L, Topic.JAVA, s, Verdict.CORRECT, "q"))
                .toList();
        when(repository.findByChatIdAndTopic(1L, Topic.JAVA)).thenReturn(history);

        // nextSubtopic picks randomly among uncovered ones — sample repeatedly to catch any leak.
        for (int i = 0; i < 50; i++) {
            String result = service.nextSubtopic(1L, Topic.JAVA);
            assertThat(covered).doesNotContain(result);
            assertThat(TopicSubtopics.forTopic(Topic.JAVA)).contains(result);
        }
    }

    @Test
    void nextSubtopicWhenAllCoveredPicksTheClearWeakest() {
        List<String> all = TopicSubtopics.forTopic(Topic.JAVA);
        List<AnswerRecord> history = new ArrayList<>();
        for (String subtopic : all) {
            history.add(new AnswerRecord(1L, Topic.JAVA, subtopic, Verdict.CORRECT, "q"));
        }
        // Make "Concurrency" clearly the weakest with extra WRONG answers.
        history.add(new AnswerRecord(1L, Topic.JAVA, "Concurrency", Verdict.WRONG, "q2"));
        history.add(new AnswerRecord(1L, Topic.JAVA, "Concurrency", Verdict.WRONG, "q3"));
        when(repository.findByChatIdAndTopic(1L, Topic.JAVA)).thenReturn(history);

        assertThat(service.nextSubtopic(1L, Topic.JAVA)).isEqualTo("Concurrency");
    }

    /**
     * Documents current tie-break behavior rather than asserting it's required: when all
     * subtopics are covered with equal weakness scores, Stream.max resolves ties to the
     * first element encountered (TopicSubtopics' declared order), not randomly.
     */
    @Test
    void nextSubtopicWhenAllCoveredAndTiedPicksFirstInDeclaredOrder() {
        List<String> all = TopicSubtopics.forTopic(Topic.JAVA);
        List<AnswerRecord> history = all.stream()
                .map(s -> new AnswerRecord(1L, Topic.JAVA, s, Verdict.CORRECT, "q"))
                .toList();
        when(repository.findByChatIdAndTopic(1L, Topic.JAVA)).thenReturn(history);

        assertThat(service.nextSubtopic(1L, Topic.JAVA)).isEqualTo(all.getFirst());
    }

    @Test
    void nextSubtopicIgnoresHistoryRecordsWithNullSubtopicForCoverage() {
        List<AnswerRecord> history = List.of(
                new AnswerRecord(1L, Topic.JAVA, null, Verdict.CORRECT, "q")
        );
        when(repository.findByChatIdAndTopic(1L, Topic.JAVA)).thenReturn(history);

        // Nothing real is covered, so the result must still be a real, uncovered subtopic.
        String result = service.nextSubtopic(1L, Topic.JAVA);
        assertThat(TopicSubtopics.forTopic(Topic.JAVA)).contains(result);
    }

    @Test
    void nextSubtopicThrowsOnNullTopic() {
        assertThatThrownBy(() -> service.nextSubtopic(1L, null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void previousQuestionsWithNoHistoryReturnsEmptyList() {
        when(repository.findByChatIdAndTopic(1L, Topic.JAVA)).thenReturn(List.of());

        assertThat(service.previousQuestions(1L, Topic.JAVA)).isEmpty();
    }

    @Test
    void previousQuestionsFiltersOutNullQuestionText() {
        List<AnswerRecord> history = List.of(
                new AnswerRecord(1L, Topic.JAVA, "Collections", Verdict.CORRECT, null),
                new AnswerRecord(1L, Topic.JAVA, "Collections", Verdict.CORRECT, "What is a HashMap?")
        );
        when(repository.findByChatIdAndTopic(1L, Topic.JAVA)).thenReturn(history);

        assertThat(service.previousQuestions(1L, Topic.JAVA)).containsExactly("What is a HashMap?");
    }
}
