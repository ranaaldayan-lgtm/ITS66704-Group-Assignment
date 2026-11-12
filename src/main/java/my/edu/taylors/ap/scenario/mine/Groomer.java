package my.edu.taylors.ap.scenario.mine;

/**
 * A grooming staff member available for appointment assignment.
 *
 * <p>Each groomer has a maximum pet size they are trained to
 * handle. This value is the largest of {@code "S"}, {@code "M"},
 * {@code "L"} or {@code "XL"}; a groomer with
 * {@code maxSize = "L"} may handle Small, Medium or Large pets
 * but not Extra Large.</p>
 *
 * <p>Loaded from {@code groomers.json} as read-only seed data.
 * The order of entries in the file is the search order the
 * scheduler uses in rule P4 (first-available wins).</p>
 *
 * @param name     display name of the groomer
 * @param maxSize  largest pet size this groomer can handle
 */
public record Groomer(String name, String maxSize) { }
