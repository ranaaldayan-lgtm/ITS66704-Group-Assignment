package my.edu.taylors.ap.scenario.mine;

/**
 * Immutable mapping between a breed name (as it appears in
 * {@code breeds.json}) and the standard size category used by
 * the Group 19 house rules (P1 size factor, P2 size surcharge).
 *
 * <p>The size category is one of {@code "S"}, {@code "M"},
 * {@code "L"} or {@code "XL"}. This record is treated as
 * read-only reference data loaded once at startup via
 * {@link my.edu.taylors.ap.data.JsonStore}.</p>
 *
 * @param breed the common breed name, e.g. "Golden Retriever"
 * @param size  one of "S", "M", "L", "XL"
 */
public record Breed(String breed, String size) {

    /** Size-category constants used across the service layer. */
    public static final String SMALL        = "S";
    public static final String MEDIUM       = "M";
    public static final String LARGE        = "L";
    public static final String EXTRA_LARGE  = "XL";
}
