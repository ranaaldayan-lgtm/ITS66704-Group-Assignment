// AI-ASSISTED: ChatGPT, 2026-12-12
package my.edu.taylors.ap;

import my.edu.taylors.ap.scenario.mine.Estimate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EstimateValidationTest {

    static final String QUILLMARK = "generated";

    @Test
    void rejectsNegativeMonetaryAmounts() {
        assertThrows(IllegalArgumentException.class,
                () -> new Estimate("FULL", "M", 90,
                        -1, 0, 0, 8500));

        assertThrows(IllegalArgumentException.class,
                () -> new Estimate("FULL", "M", 90,
                        8500, -1, 0, 8500));

        assertThrows(IllegalArgumentException.class,
                () -> new Estimate("FULL", "M", 90,
                        8500, 0, -1, 8500));

        assertThrows(IllegalArgumentException.class,
                () -> new Estimate("FULL", "M", 90,
                        8500, 0, 0, -1));
    }

    @Test
    void formatsPositiveAndZeroAmountsCorrectly() {
        var estimate = new Estimate(
                "FULL", "M", 90, 8500, 1250, 500, 9250);

        assertTrue(estimate.describe().contains("RM 92.50"));

        var zero = new Estimate(
                "FULL", "M", 90, 0, 0, 0, 0);

        assertTrue(zero.describe().contains("RM 0.00"));
    }
}