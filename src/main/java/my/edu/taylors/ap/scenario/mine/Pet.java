package my.edu.taylors.ap.scenario.mine;

/**
 * A registered pet belonging to one owner.
 *
 * <p>Loaded from {@code pets.json} as read-only seed data. The
 * {@code visits} counter records how many grooming visits the
 * pet has completed; a value of {@code 0} indicates the pet is
 * eligible for the first-visit discount in rule P3.</p>
 *
 * <p>Owner isolation is enforced at the tool layer by matching
 * {@code ownerId} against the current {@code @MemoryId}, so one
 * user cannot see or book another user's pet.</p>
 *
 * @param petId    unique pet identifier, e.g. "PET-001"
 * @param name     the pet's given name
 * @param breed    breed name matching an entry in {@code breeds.json}
 * @param ownerId  owner identifier, e.g. "OWN-01"
 * @param visits   number of completed grooming visits so far
 */
public record Pet(
        String petId,
        String name,
        String breed,
        String ownerId,
        int visits) {

    /**
     * Convenience check used by P3: a pet is eligible for the
     * first-visit discount when it has no completed visits yet.
     *
     * @return {@code true} if this pet has never been groomed here
     */
    public boolean isFirstVisit() {
        return visits == 0;
    }
}