// AI-ASSISTED: ChatGPT, 2026-12-12
package my.edu.taylors.ap.scenario.mine;

import java.util.Locale;

/**
 * Immutable result of a price-and-duration calculation produced
 * by {@code GroomingService.estimate(...)}. Combines the outcome
 * of all three monetary rules in one object:
 *
 * <ul>
 *   <li>P1 - rounded-up service duration in minutes</li>
 *   <li>P2 - base price plus size surcharge (both in sen)</li>
 *   <li>P3 - first-visit discount, applied to the base price only
 *       and already rounded half-up to the sen</li>
 * </ul>
 *
 * <p>All monetary amounts are stored in sen as primitives
 * (never {@code double}) so there is no floating-point error at
 * the display boundary.</p>
 *
 * @param serviceCode   the service that was quoted, e.g. "FULL"
 * @param size          pet size derived from the breed ("S"/"M"/"L"/"XL")
 * @param minutes       final duration from P1 (multiple of 15)
 * @param basePriceSen  original service price in sen
 * @param surchargeSen  P2 size surcharge in sen
 * @param discountSen   P3 first-visit discount in sen (0 if not first visit)
 * @param totalSen      final total = basePrice - discount + surcharge
 */
public record Estimate(
        String serviceCode,
        String size,
        int minutes,
        long basePriceSen,
        long surchargeSen,
        long discountSen,
        long totalSen) {

    public Estimate {
        if (basePriceSen < 0 || surchargeSen < 0
                || discountSen < 0 || totalSen < 0) {
            throw new IllegalArgumentException(
                    "Estimate monetary amounts cannot be negative");
        }
    }

    /**
     * Returns a short human-readable summary of this estimate
     * for display in the quotation tool's reply to the model.
     *
     * <p>Example output:
     * {@code "FULL for a Large pet: 120 min, RM 115.00
     * (base RM 85.00 + surcharge RM 30.00)"}.</p>
     *
     * @return formatted summary suitable for the chat reply
     */
    public String describe() {
        StringBuilder out = new StringBuilder();
        out.append(serviceCode)
                .append(" for a ").append(sizeLabel(size)).append(" pet: ")
                .append(minutes).append(" min, ")
                .append(formatRm(totalSen))
                .append(" (base ").append(formatRm(basePriceSen));
        if (surchargeSen > 0) {
            out.append(" + surcharge ").append(formatRm(surchargeSen));
        }
        if (discountSen > 0) {
            out.append(" - first-visit discount ").append(formatRm(discountSen));
        }
        out.append(").");
        return out.toString();
    }

    /** Converts a raw sen amount into a RM-prefixed decimal string. */
    private static String formatRm(long sen) {
        return String.format(Locale.ROOT, "RM %d.%02d", sen / 100, sen % 100);
    }

    /** Converts the compact size code to a readable word. */
    private static String sizeLabel(String size) {
        return switch (size) {
            case "S"  -> "Small";
            case "M"  -> "Medium";
            case "L"  -> "Large";
            case "XL" -> "Extra Large";
            default   -> size;
        };
    }
}