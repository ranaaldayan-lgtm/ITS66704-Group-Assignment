// AI-ASSISTED: ChatGPT, 2026-12-12
package my.edu.taylors.ap.ui;

import my.edu.taylors.ap.data.JsonStore;
import my.edu.taylors.ap.scenario.mine.Appointment;
import my.edu.taylors.ap.scenario.mine.Pet;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DataPreviewPrivacyTest {

    static final String QUILLMARK = "generated";

    @TempDir
    Path dir;

    @Test
    void appointmentPreviewShowsOnlyCurrentOwner() throws Exception {
        Path file = dir.resolve("appointments.json");

        JsonStore.of(file, Appointment.class).saveAll(List.of(
                new Appointment("GR-0001", "PET-001", "BATH",
                        "Mei", "2026-12-15", "09:00", "10:00",
                        4500, "OWN-01"),
                new Appointment("GR-0002", "PET-002", "FULL",
                        "Kenji", "2026-12-15", "10:00", "12:00",
                        8500, "OWN-02")));

        String first = ChatView.readQuietly(file, "OWN-01");
        String second = ChatView.readQuietly(file, "OWN-02");

        assertTrue(first.contains("GR-0001"));
        assertFalse(first.contains("GR-0002"));
        assertTrue(second.contains("GR-0002"));
        assertFalse(second.contains("GR-0001"));
    }

    @Test
    void petPreviewShowsOnlyCurrentOwner() throws Exception {
        Path file = dir.resolve("pets.json");

        JsonStore.of(file, Pet.class).saveAll(List.of(
                new Pet("PET-001", "Mochi", "Shih Tzu", "OWN-01", 3),
                new Pet("PET-002", "Lucky", "Poodle", "OWN-02", 1)));

        String first = ChatView.readQuietly(file, "own-01");

        assertTrue(first.contains("PET-001"));
        assertFalse(first.contains("PET-002"));
        assertEquals("[]", ChatView.readQuietly(file, ""));
        assertEquals("[]", ChatView.readQuietly(file, "OWN-99"));
        assertEquals("[]", ChatView.readQuietly(file, null));
    }

    @Test
    void unknownFileDoesNotExposeRawContent() throws Exception {
        Path file = dir.resolve("private.json");

        java.nio.file.Files.writeString(file, "private content");

        assertFalse(ChatView.readQuietly(file, "OWN-01")
                .contains("private content"));
    }
}