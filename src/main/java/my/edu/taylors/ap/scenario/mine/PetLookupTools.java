// AI-ASSISTED: Gemini, 2026-11-24
package my.edu.taylors.ap.scenario.mine;

import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.data.JsonStore;

import java.util.List;

/**
 * Member 4 original tool: lists registered pets belonging ONLY
 * to the currently logged-in owner.
 */
public class PetLookupTools {

    private final JsonStore<Pet> pets;

    public PetLookupTools(JsonStore<Pet> pets) {
        this.pets = pets;
    }

    @Tool("List all registered pets for the currently logged-in owner. "
            + "Call this when the user asks to view, check, or list their pets or first-visit eligibility. "
            + "Read-only: only returns pets belonging to the current owner.")
    public String listMyPets(@ToolMemoryId String ownerId) throws DataAccessException {
        if (ownerId == null || ownerId.isBlank()) {
            return "No active user ID. Please enter your owner ID in the User box.";
        }

        String normalizedOwner = ownerId.trim();
        List<Pet> allPets = pets.findAll();
        StringBuilder sb = new StringBuilder();
        int count = 0;

        for (Pet pet : allPets) {
            if (pet.ownerId() != null && pet.ownerId().equalsIgnoreCase(normalizedOwner)) {
                count++;
                String visitStatus = pet.isFirstVisit()
                        ? "First visit eligible (0 prior visits)"
                        : "Completed visits: " + pet.visits();

                sb.append("- ")
                        .append(pet.petId())
                        .append(" | Name: ").append(pet.name())
                        .append(" | Breed: ").append(pet.breed())
                        .append(" | ").append(visitStatus)
                        .append("\n");
            }
        }

        if (count == 0) {
            return "No registered pets found for owner " + normalizedOwner + ".";
        }

        return "Pets for " + normalizedOwner + " (" + count + "):\n" + sb;
    }
}