package com.ai.interview.bot.domain;

import java.util.List;
import java.util.Map;

public class TopicSubtopics {

    public static final Map<Topic, List<String>> ALL = Map.of(
            Topic.JAVA, List.of(
                    "Collections", "Concurrency", "OOP",
                    "JVM & Memory", "Streams & Lambdas", "Exception Handling", "Spring Framework"
            ),
            Topic.SQL, List.of(
                    "Joins", "Indexing & Performance", "Transactions",
                    "Aggregations & Grouping", "Subqueries & CTEs", "Schema Design"
            ),
            Topic.SYSTEM_DESIGN, List.of(
                    "Scalability", "Caching", "Database Selection",
                    "Load Balancing", "API Design", "Message Queues"
            )
    );

    public static List<String> forTopic(Topic topic) {
        return ALL.get(topic);
    }
}
