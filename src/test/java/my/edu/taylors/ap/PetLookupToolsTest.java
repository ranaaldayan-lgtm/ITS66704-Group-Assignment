package my.edu.taylors.ap;

import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.data.JsonStore;
import my.edu.taylors.ap.scenario.mine.Pet;
import my.edu.taylors.ap.scenario.mine.PetLookupTools;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PetLookupToolsTest {

    @TempDir
    Path tempDir;

    @Test
    void listsOnlyCurrentOwnersPetsAndShowsFirstVisitStatus() throws DataAccessException {
        JsonStore<Pet> store = JsonStore.of(tempDir.resolve("pets.json"), Pet.class);
        store.saveAll(List.of(
                new Pet("PET-001", "Mochi", "Poodle", "OWN-01", 0),
                new Pet("PET-002", "Boba", "Corgi", "OWN-01", 3),
                new Pet("PET-003", "Luna", "Shih Tzu", "OWN-02", 0)
        ));

        PetLookupTools tools = new PetLookupTools(store);
        String result = tools.listMyPets("OWN-01");

        assertTrue(result.contains("PET-001"));
        assertTrue(result.contains("Mochi"));
        assertTrue(result.contains("First visit eligible"));
        assertTrue(result.contains("PET-002"));
        assertTrue(result.contains("Completed visits: 3"));
        assertFalse(result.contains("PET-003"));
        assertFalse(result.contains("Luna"));
    }

    @Test
    void handlesUnknownOwnerAndBlankOwnerId() throws DataAccessException {
        JsonStore<Pet> store = JsonStore.of(tempDir.resolve("pets.json"), Pet.class);
        store.saveAll(List.of(
                new Pet("PET-001", "Mochi", "Poodle", "OWN-01", 0)
        ));

        PetLookupTools tools = new PetLookupTools(store);

        assertTrue(tools.listMyPets("OWN-99").contains("No registered pets found"));
        assertTrue(tools.listMyPets("  ").contains("No active user ID"));
    }
}