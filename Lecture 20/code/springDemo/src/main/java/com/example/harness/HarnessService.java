package com.example.harness;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class HarnessService {

    private final ChatClient chatClient;
    private final Map<String, TaskState> tasks = new HashMap<String, TaskState>();

    public HarnessService(ChatClient.Builder builder) {

        this.chatClient = builder.build();
    }

    public TaskState getTask(String id) {

        return tasks.get(id);
    }

    public TaskState run(String version, String mode) {

        TaskState task = new TaskState(UUID.randomUUID().toString(), version, mode);
        tasks.put(task.id, task); // Our fake database
        task.history.add("USER: Prepare release notes for version " + version);

        try {
            // 1. Spring AI lets the model call our dummy Jira tool.
            task.steps.add("Asking AI to fetch Jira tickets");

            String reply = chatClient.prompt()
                    .system("You are a release assistant. Call getTickets before answering.")
                    .user("Call getTickets for version " + version + ". Do not invent tickets.")
                    .tools(new JiraTools(task))
                    .call()
                    .content();

            if (task.tickets.isEmpty()) {
                task.status = "FAILED";
                task.error = "Jira tool did not return tickets.";
                return task;
            }

            task.history.add("ASSISTANT: " + reply);

            // 2. Our harness controls generation, validation and retries.
            for (int i = 1; i <= 3; i++) {

                task.attempt = i;
                task.steps.add("Generating draft " + i);

                String context = "Conversation history:\n" +
                        String.join("\n", task.history) +
                        "\n\nCompleted tickets:\n" + task.tickets +
                        "\n\nWrite release notes with every ticket ID.";

                task.draft = chatClient.prompt()
                        .system("Write short release notes. Use headings: Features, Improvements, Bug Fixes. " +
                                "Include each ticket ID exactly as provided.")
                        .user(context)
                        .call()
                        .content();

                // Deliberately introduce one mistake for the classroom demo.
                if ("missing".equals(mode) && i == 1) {
                    task.draft = task.draft.replace("PROJ-105", "");
                }

                task.history.add("ASSISTANT DRAFT " + i + ": " + task.draft);

                // Our entire evaluation: does the draft contain all four IDs?
                task.error = "";

                for (String id : Arrays.asList("PROJ-101", "PROJ-102", "PROJ-104", "PROJ-105")) {
                    if (!task.draft.contains(id)) {
                        task.error += id + " is missing. ";
                    }
                }

                if (task.error.isEmpty()) {
                    task.status = "COMPLETED";
                    task.steps.add("Validation passed. Task completed.");
                    return task;
                }

                task.steps.add("Validation failed: " + task.error);
                task.history.add("VALIDATOR: " + task.error);
            }

            task.status = "FAILED";
            task.error = "Still invalid after three drafts. " + task.error;

        } catch (Exception e) {
            task.status = "FAILED";
            task.error = e.getMessage() == null ? "Task failed" : e.getMessage();
        }

        return task;
    }
}
