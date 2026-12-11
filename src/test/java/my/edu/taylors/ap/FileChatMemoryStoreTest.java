// AI-ASSISTED: ChatGPT, 2026-12-12
// AI-ASSISTED: ChatGPT, 2026-12-09
package my.edu.taylors.ap;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import my.edu.taylors.ap.memory.FileChatMemoryStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import my.edu.taylors.ap.llm.AssistantFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileChatMemoryStoreTest {

    @TempDir
    Path tempDir;

    @Test
    void persistsAndRestoresConversationAcrossStoreInstances() {
        FileChatMemoryStore writer = new FileChatMemoryStore(tempDir);
        List<ChatMessage> messages = List.of(
                UserMessage.from("Hi, I want to check my pets."),
                AiMessage.from("Sure! Let me look up your registered pets.")
        );
        writer.updateMessages("OWN-01", messages);

        // Simulate app restart with a fresh FileChatMemoryStore instance
        FileChatMemoryStore reader = new FileChatMemoryStore(tempDir);
        List<ChatMessage> restored = reader.getMessages("OWN-01");

        assertEquals(2, restored.size());
        assertTrue(Files.exists(tempDir.resolve("OWN-01.json")));
    }

    @Test
    void preventsPathTraversalAndQuarantinesCorruptJson() throws IOException {
        FileChatMemoryStore store = new FileChatMemoryStore(tempDir);
        store.updateMessages("../../escape", List.of(UserMessage.from("test")));

        // File must stay inside tempDir rather than escaping upward
        try (Stream<Path> files = Files.list(tempDir)) {
            assertTrue(files.anyMatch(p -> p.getFileName().toString().endsWith(".json")));
        }
        assertFalse(Files.exists(tempDir.getParent().resolve("escape.json")));

        // Corrupt the JSON file and verify it quarantines and returns empty history
        Path ownFile = tempDir.resolve("OWN-02.json");
        Files.writeString(ownFile, "{ not valid json !!!");
        List<ChatMessage> recovered = store.getMessages("OWN-02");

        assertTrue(recovered.isEmpty());
        assertFalse(Files.exists(ownFile));
        try (Stream<Path> files = Files.list(tempDir)) {
            assertTrue(files.anyMatch(p -> p.getFileName().toString().startsWith("OWN-02.json.corrupt-")));
        }
    }

    // Verify that each user has a separate conversation history.
    @Test
    void keepsConversationsSeparateForDifferentUsers() {
        FileChatMemoryStore store = new FileChatMemoryStore(tempDir);

        List<ChatMessage> userOneMessages = List.of(
                UserMessage.from("My pet is Milo."),
                AiMessage.from("Your pet is Milo.")
        );

        List<ChatMessage> userTwoMessages = List.of(
                UserMessage.from("My pet is Luna."),
                AiMessage.from("Your pet is Luna.")
        );

        store.updateMessages("OWN-01", userOneMessages);
        store.updateMessages("OWN-02", userTwoMessages);

        assertEquals(userOneMessages, store.getMessages("OWN-01"));
        assertEquals(userTwoMessages, store.getMessages("OWN-02"));

        assertTrue(Files.exists(tempDir.resolve("OWN-01.json")));
        assertTrue(Files.exists(tempDir.resolve("OWN-02.json")));
    }

    // Verify that both conversations are restored after a simulated restart.
    @Test
    void restoresSeparateUserConversationsAfterRestart() {
        FileChatMemoryStore writer = new FileChatMemoryStore(tempDir);

        List<ChatMessage> userOneMessages = List.of(
                UserMessage.from("My pet is Milo."),
                AiMessage.from("Your pet is Milo.")
        );

        List<ChatMessage> userTwoMessages = List.of(
                UserMessage.from("My pet is Luna."),
                AiMessage.from("Your pet is Luna.")
        );

        writer.updateMessages("OWN-01", userOneMessages);
        writer.updateMessages("OWN-02", userTwoMessages);

        FileChatMemoryStore reader = new FileChatMemoryStore(tempDir);

        assertEquals(userOneMessages, reader.getMessages("OWN-01"));
        assertEquals(userTwoMessages, reader.getMessages("OWN-02"));
    }

    // Verify that corrupted memory can be recovered without affecting other users.
    @Test
    void recoversFromCorruptionWithoutAffectingOtherUsers() throws IOException {
        FileChatMemoryStore store = new FileChatMemoryStore(tempDir);

        List<ChatMessage> userOneMessages = List.of(
                UserMessage.from("My pet is Milo.")
        );

        List<ChatMessage> userTwoMessages = List.of(
                UserMessage.from("My pet is Luna.")
        );

        store.updateMessages("OWN-01", userOneMessages);
        store.updateMessages("OWN-02", userTwoMessages);

        Path corruptedFile = tempDir.resolve("OWN-01.json");
        Files.writeString(corruptedFile, "{ invalid json");

        assertTrue(store.getMessages("OWN-01").isEmpty());
        assertFalse(Files.exists(corruptedFile));
        assertEquals(userTwoMessages, store.getMessages("OWN-02"));

        List<ChatMessage> newMessages = List.of(
                UserMessage.from("Starting a new conversation.")
        );

        store.updateMessages("OWN-01", newMessages);

        FileChatMemoryStore reader = new FileChatMemoryStore(tempDir);

        assertEquals(newMessages, reader.getMessages("OWN-01"));
        assertEquals(userTwoMessages, reader.getMessages("OWN-02"));
    }

    // Verify that only the latest 20 messages are retained and persisted.
    @Test
    void retainsOnlyMessagesWithinMemoryWindow() {
        FileChatMemoryStore store = new FileChatMemoryStore(tempDir);

        MessageWindowChatMemory memory = MessageWindowChatMemory.builder()
                .id("OWN-01")
                .maxMessages(AssistantFactory.MEMORY_WINDOW)
                .chatMemoryStore(store)
                .build();

        int windowSize = AssistantFactory.MEMORY_WINDOW;

        for (int i = 1; i <= windowSize + 5; i++) {
            memory.add(UserMessage.from("Message " + i));
        }

        List<ChatMessage> retained = memory.messages();

        assertEquals(windowSize, retained.size());
        assertEquals(UserMessage.from("Message 6"), retained.get(0));
        assertEquals(UserMessage.from("Message " + (windowSize + 5)),
                retained.get(retained.size() - 1));

        assertEquals(retained, store.getMessages("OWN-01"));
    }

    // Regression test for user IDs that previously shared the same filename.
    @Test
    void preventsMemoryCollisionsBetweenDifferentUserIds() {
        FileChatMemoryStore store = new FileChatMemoryStore(tempDir);

        List<ChatMessage> firstMessages = List.of(
                UserMessage.from("First conversation.")
        );

        List<ChatMessage> secondMessages = List.of(
                UserMessage.from("Second conversation.")
        );

        store.updateMessages("user/01", firstMessages);
        store.updateMessages("user_01", secondMessages);

        assertEquals(firstMessages, store.getMessages("user/01"));
        assertEquals(secondMessages, store.getMessages("user_01"));
    }


    @Test
    void isolatesIdsDifferingOnlyByCase() {
        var store = new FileChatMemoryStore(tempDir);

        store.updateMessages("User01",
                List.of(UserMessage.from("First")));

        store.updateMessages("user01",
                List.of(UserMessage.from("Second")));

        assertEquals(List.of(UserMessage.from("First")),
                store.getMessages("User01"));

        assertEquals(List.of(UserMessage.from("Second")),
                store.getMessages("user01"));
    }

    @Test
    void supportsLongAndReservedIdentifiers() throws IOException {
        var store = new FileChatMemoryStore(tempDir);

        var ids = List.of(
                "CON", "NUL", "COM1",
                "x".repeat(300),
                "\u732b".repeat(100));

        for (String id : ids) {
            List<ChatMessage> messages =
                    List.of(UserMessage.from(id));

            store.updateMessages(id, messages);

            assertEquals(messages, store.getMessages(id));
        }

        try (var files = Files.list(tempDir)) {
            var saved = files.toList();

            assertEquals(ids.size(), saved.size());

            assertTrue(saved.stream().allMatch(
                    Files::isRegularFile));
        }
    }

    @Test
    void preservesLegacyOfficialAndEncodedMemory() throws IOException {

        List<ChatMessage> messages =
                List.of(UserMessage.from("Legacy history"));

        String json = dev.langchain4j.data.message
                .ChatMessageSerializer.messagesToJson(messages);

        Files.writeString(tempDir.resolve("OWN-01.json"), json);

        Files.writeString(
                tempDir.resolve("~757365722f3031.json"), json);

        var store = new FileChatMemoryStore(tempDir);

        assertEquals(messages, store.getMessages("OWN-01"));
        assertEquals(messages, store.getMessages("own-01"));
        assertEquals(messages, store.getMessages("user/01"));
    }

    @Test
    void replacesMemoryWithoutLeavingTemporaryFiles()
            throws IOException {

        var store = new FileChatMemoryStore(tempDir);

        store.updateMessages("OWN-01",
                List.of(UserMessage.from("Old history")));

        List<ChatMessage> updated =
                List.of(UserMessage.from("New history"));

        store.updateMessages("OWN-01", updated);

        assertEquals(updated,
                new FileChatMemoryStore(tempDir)
                        .getMessages("OWN-01"));

        try (var files = Files.list(tempDir)) {
            assertFalse(files.anyMatch(p ->
                    p.toString().endsWith(".tmp")));
        }
    }

    @Test
    void removesTemporaryFileAfterFailedWrite()
            throws IOException {

        Path blocked = Files.createDirectory(
                tempDir.resolve("OWN-03.json"));

        Files.writeString(blocked.resolve("keep.txt"), "keep");

        var store = new FileChatMemoryStore(tempDir);

        org.junit.jupiter.api.Assertions.assertThrows(
                java.io.UncheckedIOException.class,
                () -> store.updateMessages("OWN-03",
                        List.of(UserMessage.from("Test"))));

        assertTrue(Files.exists(blocked.resolve("keep.txt")));

        try (var files = Files.list(tempDir)) {
            assertFalse(files.anyMatch(p ->
                    p.toString().endsWith(".tmp")));
        }
    }

}