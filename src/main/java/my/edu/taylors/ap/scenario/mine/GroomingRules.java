package my.edu.taylors.ap.scenario.mine;

import my.edu.taylors.ap.config.GroupProfile;

/**
 * Seeded rule parameters for Group 19, loaded once at startup
 * from {@link GroupProfile}. All fields are stored in a form
 * that keeps the arithmetic in integer domain so that the money
 * and duration rules remain exact.
 *
 * <p>Group 19 seeded values (from GroupSeeder):</p>
 * <ul>
 *   <li>P1 size factors: {@code largeFactorTenths = 13} (1.3),
 *       {@code xlFactorTenths = 16} (1.6)</li>
 *   <li>P2 Large surcharge: {@code largeSurchargeSen = 3000}
 *       (RM 30.00); XL surcharge is always {@code 2 * largeSurchargeSen}</li>
 *   <li>P3 first-visit discount: {@code firstVisitPercent = 15}</li>
 * </ul>
 *
 * <p>Factors are stored as tenths (an integer, not a double) to
 * avoid any floating-point error when the service layer computes
 * {@code baseMinutes * factorTenths / 10}.</p>
 *
 * @param largeFactorTenths   P1 size factor for L, in tenths (13 = 1.3)
 * @param xlFactorTenths      P1 size factor for XL, in tenths
 * @param largeSurchargeSen   P2 surcharge for L, in sen
 * @param firstVisitPercent   P3 discount percentage applied to base price
 */
public record GroomingRules(
        int largeFactorTenths,
        int xlFactorTenths,
        int largeSurchargeSen,
        int firstVisitPercent) {

    /** Business hours start (opening), minutes from midnight. */
    public static final int OPEN_MINUTE = 9 * 60;      // 09:00

    /** Business hours end (closing), minutes from midnight. */
    public static final int CLOSE_MINUTE = 18 * 60;    // 18:00

    /** P1 minutes are always rounded UP to this granularity. */
    public static final int SLOT_GRANULARITY_MINUTES = 15;

    /** Builds the rule record from this group's seeded parameters. */
    public static GroomingRules from(GroupProfile profile) {
        return new GroomingRules(
                profile.param("LF"),
                profile.param("XF"),
                profile.param("X"),
                profile.param("D"));
    }

    /**
     * Returns the P1 size factor (in tenths) for the given size
     * category. Small pets always have factor 10 (= 1.0) and
     * Medium pets always have 12 (= 1.2); Large and XL use the
     * group-seeded values.
     *
     * @param size one of "S", "M", "L", "XL"
     * @return factor in tenths, e.g. 13 for Group 19 Large
     * @throws IllegalArgumentException if the size is unknown
     */
    public int factorTenths(String size) {
        return switch (size) {
            case "S"  -> 10;
            case "M"  -> 12;
            case "L"  -> largeFactorTenths;
            case "XL" -> xlFactorTenths;
            default   -> throw new IllegalArgumentException(
                    "Unknown pet size: " + size);
        };
    }

    /**
     * Returns the P2 surcharge in sen for the given size category.
     * Small and Medium pets pay no surcharge; XL pays twice the
     * Large surcharge.
     *
     * @param size one of "S", "M", "L", "XL"
     * @return surcharge in sen (never negative)
     */
    public int surchargeSen(String size) {
        return switch (size) {
            case "L"  -> largeSurchargeSen;
            case "XL" -> 2 * largeSurchargeSen;
            default   -> 0;
        };
    }
}