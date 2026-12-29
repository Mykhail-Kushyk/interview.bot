package com.ai.interview.bot.claude;

import com.ai.interview.bot.domain.Level;
import com.ai.interview.bot.domain.Topic;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ClaudeService {

    private final ChatClient chatClient;

    public ClaudeService(ChatClient.Builder builder) {
        this.chatClient = builder.defaultAdvisors(new ClaudeLoggingAdvisor()).build();
    }

    public String generateQuestion(Topic topic, String subtopic, List<String> previousQuestions, Level level) {
        String historySection = previousQuestions.isEmpty() ? "" :
                "\nDo NOT repeat any of these previously asked questions:\n" +
                previousQuestions.stream().map(q -> "- " + q).collect(Collectors.joining("\n"));

        String prompt = """
                You are an experienced IT interviewer.
                Topic: %s
                Subtopic to focus on: %s
                Candidate level: %s
                Generate one practical interview question appropriate for this level.%s
                Rules:
                - Ask exactly ONE focused question — no compound questions, no "and also", no follow-ups bundled in
                - One or two sentences maximum
                - Return only the question text, no preamble, no numbering
                """.formatted(topic.getDisplayName(), subtopic, level.getDisplayName(), historySection);

        return chatClient.prompt().user(prompt)
                .advisors(a -> a.param(ClaudeLoggingAdvisor.PURPOSE, "question"))
                .call().entity(GeneratedQuestion.class).question();
    }

    public EvaluationResult evaluateAnswer(Topic topic, String question, String answer, Level level) {
        String prompt = """
                You are an experienced IT interviewer and coach.
                Topic: %s
                Candidate level: %s
                Interview question: %s
                Candidate's answer: %s

                Evaluate the answer with the bar appropriate for a %s developer.
                Be concise — maximum 4 points total.
                Keep the whole feedback under 3000 characters.

                Format your response using Telegram HTML:
                - Section headers: <b>Header</b>
                - Inline code or class names: <code>ClassName</code>
                - Code blocks: <pre><code>code here</code></pre>
                - For angle brackets inside code (generics etc.) use &lt; and &gt;
                - Bullet points: plain dash (-)
                - No markdown, no asterisks, no # headers

                Structure the feedback as:
                <b>Correct</b>
                - what the candidate got right

                <b>Missing / Wrong</b>
                - what was missing or incorrect, with a brief ideal explanation
                """.formatted(topic.getDisplayName(), level.getDisplayName(), question, answer, level.getDisplayName());

        return chatClient.prompt().user(prompt)
                .advisors(a -> a.param(ClaudeLoggingAdvisor.PURPOSE, "evaluation"))
                .call().entity(EvaluationResult.class);
    }
}
