package com.ai.interview.bot;

import com.ai.interview.bot.domain.AnswerRecord;
import com.ai.interview.bot.domain.Level;
import com.ai.interview.bot.domain.SessionState;
import com.ai.interview.bot.domain.Topic;
import com.ai.interview.bot.domain.TopicSubtopics;
import com.ai.interview.bot.domain.Verdict;
import com.ai.interview.bot.support.IntegrationTest;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class InterviewFlowIT extends IntegrationTest {

    private static final String FIRST_QUESTION = "What is a HashMap?";
    private static final String SECOND_QUESTION = "What is a deadlock?";
    private static final String FEEDBACK = "<b>Correct</b>\n- knows it stores key-value pairs";

    @Test
    void userPicksTopicAndLevelAnswersAndGetsFeedbackAndNextQuestion() {
        claude.willAskQuestions(FIRST_QUESTION, SECOND_QUESTION);
        claude.willEvaluateAs(Verdict.PARTIAL, FEEDBACK);

        userSends("/start");
        userSends("Java");
        userSends("Middle");
        userSends("It stores key-value pairs");

        // What the user saw in the chat
        assertThat(telegram.sentTexts()).satisfiesExactly(
                text -> assertThat(text).startsWith("Welcome!"),
                text -> assertThat(text).startsWith("Choose your level:"),
                text -> assertThat(text).isEqualTo("Generating a Middle Java question..."),
                text -> assertThat(text).isEqualTo(FIRST_QUESTION),
                text -> assertThat(text).isEqualTo("Evaluating your answer..."),
                text -> assertThat(text).isEqualTo(FEEDBACK),
                text -> assertThat(text).isEqualTo("Generating next question..."),
                text -> assertThat(text).isEqualTo(SECOND_QUESTION));

        // What Claude was asked
        assertThat(claude.evaluationRequests()).singleElement().asString()
                .contains(FIRST_QUESTION, "It stores key-value pairs", "Candidate level: Middle");
        assertThat(claude.questionRequests()).hasSize(2);
        assertThat(claude.questionRequests().getLast())
                .contains("Do NOT repeat any of these", FIRST_QUESTION);

        // What was stored in Postgres
        assertThat(answers.findAll()).singleElement().satisfies(answer -> {
            assertThat(answer.getTopic()).isEqualTo(Topic.JAVA);
            assertThat(answer.getVerdict()).isEqualTo(Verdict.PARTIAL);
            assertThat(answer.getQuestionText()).isEqualTo(FIRST_QUESTION);
            // The subtopic is picked at random, so only check that it is a valid one
            assertThat(TopicSubtopics.forTopic(Topic.JAVA)).contains(answer.getSubtopic());
        });
        assertThat(sessions.findById(CHAT_ID)).hasValueSatisfying(session -> {
            assertThat(session.getState()).isEqualTo(SessionState.AWAITING_ANSWER);
            assertThat(session.getLevel()).isEqualTo(Level.MIDDLE);
            assertThat(session.getCurrentQuestion()).isEqualTo(SECOND_QUESTION);
        });
    }

    @Test
    void unknownTopicIsExplainedAndUserCanPickAgain() {
        userSends("/start");

        userSends("Python");
        assertThat(telegram.sentTexts().getLast())
                .isEqualTo("Please pick a topic: Java, SQL, or System Design.");

        userSends("SQL");
        assertThat(telegram.sentTexts().getLast()).startsWith("Choose your level:");
    }

    @Test
    void unknownLevelIsExplainedAndUserCanPickAgain() {
        claude.willAskQuestions(FIRST_QUESTION);
        userSends("/start");
        userSends("Java");

        userSends("Expert");
        assertThat(telegram.sentTexts().getLast())
                .isEqualTo("Please choose a level: Junior, Middle, or Senior.");

        userSends("Senior");
        assertThat(telegram.sentTexts().getLast()).isEqualTo(FIRST_QUESTION);
    }

    @Test
    void startInTheMiddleOfAnInterviewResetsTheSessionButKeepsAnswers() {
        claude.willAskQuestions(FIRST_QUESTION, SECOND_QUESTION);
        claude.willEvaluateAs(Verdict.CORRECT, FEEDBACK);
        userSends("/start");
        userSends("Java");
        userSends("Middle");
        userSends("It stores key-value pairs");

        userSends("/start");

        assertThat(telegram.sentTexts().getLast()).startsWith("Welcome!");
        assertThat(sessions.findById(CHAT_ID)).hasValueSatisfying(session -> {
            assertThat(session.getState()).isEqualTo(SessionState.IDLE);
            assertThat(session.getTopic()).isNull();
            assertThat(session.getLevel()).isNull();
            assertThat(session.getCurrentQuestion()).isNull();
        });
        assertThat(answers.findAll()).hasSize(1);
    }

    @Test
    void statsShowTheAnswerWithoutInterruptingTheInterview() {
        claude.willAskQuestions(FIRST_QUESTION, SECOND_QUESTION);
        claude.willEvaluateAs(Verdict.WRONG, FEEDBACK);
        userSends("/start");
        userSends("Java");
        userSends("Middle");
        userSends("No idea");

        userSends("/stats");

        assertThat(telegram.sentTexts().getLast())
                .contains("Java — 1 answered")
                .contains("0 correct, 0 partial, 1 wrong  *"); // * marks a weak subtopic
        assertThat(sessions.findById(CHAT_ID)).hasValueSatisfying(session -> {
            assertThat(session.getState()).isEqualTo(SessionState.AWAITING_ANSWER);
            assertThat(session.getCurrentQuestion()).isEqualTo(SECOND_QUESTION);
        });
    }

    @Test
    void weakestSubtopicIsAskedOnceAllAreCovered() {
        for (String subtopic : TopicSubtopics.forTopic(Topic.JAVA)) {
            Verdict verdict = subtopic.equals("Concurrency") ? Verdict.WRONG : Verdict.CORRECT;
            answers.save(new AnswerRecord(CHAT_ID, Topic.JAVA, subtopic, verdict, "Question about " + subtopic));
        }
        claude.willAskQuestions(FIRST_QUESTION);

        userSends("/start");
        userSends("Java");
        userSends("Middle");

        assertThat(claude.questionRequests()).singleElement().asString()
                .contains("Subtopic to focus on: Concurrency");
    }
}
