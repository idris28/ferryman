# Ferryman

Open-source CLI that upgrades Spring Boot 3.5 Maven apps to Spring Boot 4.2.
It runs OpenRewrite first, then an AI fix loop on what's still broken.

## Rules
- Java 21, Maven, package dev.ferryman. No Spring in this tool itself.
- Libraries: picocli, anthropic-java, javaparser, jackson-databind, junit 5, assertj.
- Never bundle or copy OpenRewrite recipe code. Invoke rewrite-maven-plugin only.
- Every build of a target project runs inside the Docker sandbox, never on the host.
- Prompts live in src/main/resources/prompts/*.md, never as Java strings.
- Every public class gets a unit test. Use saved real Maven output as test data.
- Small commits with clear messages. Don't change files outside the current task.
- Before coding, show me a short plan and wait for my OK.
- Do not add Co-Authored-By or "Generated with Claude Code" lines to commits or PR descriptions.