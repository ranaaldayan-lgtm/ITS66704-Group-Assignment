package my.edu.taylors.ap.scenario.mine;

/**
 * Catalogue entry for one grooming service offered by the shop.
 *
 * <p>Loaded from {@code services.json} as read-only seed data.
 * The {@code baseMinutes} value is the duration BEFORE the size
 * factor from rule P1 is applied; {@code basePriceSen} is the
 * price in sen BEFORE the size surcharge from rule P2 or the
 * first-visit discount from rule P3 are applied.</p>
 *
 * <p><strong>Money is always in sen (1 sen = 0.01 RM)</strong>
 * and stored as a primitive {@code long} to avoid any
 * floating-point rounding error. Never convert to {@code double}
 * for arithmetic.</p>
 *
 * @param code          unique service code, e.g. "FULL"
 * @param name          human-readable service name
 * @param baseMinutes   duration before size adjustment
 * @param basePriceSen  price in sen before surcharge/discount
 */
public record GroomService(
        String code,
        String name,
        int baseMinutes,
        long basePriceSen) { }
