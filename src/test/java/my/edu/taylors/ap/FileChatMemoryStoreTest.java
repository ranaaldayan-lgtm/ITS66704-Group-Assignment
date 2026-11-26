package my.edu.taylors.ap;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import my.edu.taylors.ap.memory.FileChatMemoryStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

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
}