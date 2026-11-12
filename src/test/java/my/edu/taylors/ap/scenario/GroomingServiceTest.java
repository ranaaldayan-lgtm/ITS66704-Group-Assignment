package my.edu.taylors.ap.scenario;

import my.edu.taylors.ap.scenario.common.RuleViolationException;
import my.edu.taylors.ap.scenario.mine.Breed;
import my.edu.taylors.ap.scenario.mine.Estimate;
import my.edu.taylors.ap.scenario.mine.GroomService;
import my.edu.taylors.ap.scenario.mine.Groomer;
import my.edu.taylors.ap.scenario.mine.GroomingExceptions;
import my.edu.taylors.ap.scenario.mine.GroomingRules;
import my.edu.taylors.ap.scenario.mine.GroomingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for GroomingService using Group 19 seeded values.
 *
 * <p>Each test is the direct, executable form of one boundary
 * case documented in Section A1 of the Part A design report.
 * No LangChain4j and no clock are required; the tests exercise
 * pure Java arithmetic to confirm that the deterministic rules
 * match the hand-computed expected values.</p>
 *
 * <p>Group 19 seeded parameters:</p>
 * <ul>
 *   <li>LF = 13 (L size factor, tenths)</li>
 *   <li>XF = 16 (XL size factor, tenths)</li>
 *   <li>X  = 3000 sen (L surcharge; XL = 6000)</li>
 *   <li>D  = 15 (first-visit discount percent)</li>
 * </ul>
 */
class GroomingServiceTest {

    private GroomingService service;

    @BeforeEach
    void buildServiceForGroup19() {
        GroomingRules rules = new GroomingRules(13, 16, 3000, 15);

        List<GroomService> catalog = List.of(
                new GroomService("BATH",   "Bath and Blow-dry",     45, 4500L),
                new GroomService("FULL",   "Full Groom",            90, 8500L),
                new GroomService("NAIL",   "Nail Trim",             15, 1500L),
                new GroomService("DESHED", "De-shedding Treatment", 60, 6500L));

        List<Breed> breeds = List.of(
                new Breed("Pomeranian",       "S"),
                new Breed("Beagle",           "M"),
                new Breed("Golden Retriever", "L"),
                new Breed("Great Dane",       "XL"));

        List<Groomer> groomers = List.of(
                new Groomer("Mei",   "M"),
                new Groomer("Kenji", "L"),
                new Groomer("Farah", "XL"));

        this.service = new GroomingService(catalog, breeds, groomers, rules);
    }

    // ============================================================
    //  A1 - Rule P1 boundary cases
    // ============================================================

    /**
     * A1 Case P1.1: exact 15-minute multiple with no rounding.
     * NAIL (15 min) x Pomeranian (S, factor 1.0) = 15 min.
     */
    @Test
    void p1_exactMultiple_isNotBumpedUp() throws RuleViolationException {
        Estimate e = service.estimate("Pomeranian", "NAIL", false);
        assertEquals(15, e.minutes(),
                "15 minutes should stay 15, not round up to 30");
    }

    /**
     * A1 Case P1.2: rounding UP forces a 15-minute jump.
     * FULL (90 min) x Golden Retriever (L, factor 1.3) = 117 -> 120 min.
     */
    @Test
    void p1_roundsUpFromOneSeventeenToOneTwenty() throws RuleViolationException {
        Estimate e = service.estimate("Golden Retriever", "FULL", false);
        assertEquals(120, e.minutes(),
                "117 raw minutes must round UP to the next 15-minute slot");
    }

    // ============================================================
    //  A1 - Rule P2 boundary cases
    // ============================================================

    /**
     * A1 Case P2.1: Medium pet pays no size surcharge.
     * FULL (RM 85.00) + Beagle (M, 0) = RM 85.00.
     */
    @Test
    void p2_mediumPetPaysNoSurcharge() throws RuleViolationException {
        Estimate e = service.estimate("Beagle", "FULL", false);
        assertEquals(8500L, e.totalSen(),
                "Medium pets should not be charged the Large surcharge");
    }

    /**
     * A1 Case P2.2: XL pet pays exactly twice the Large surcharge.
     * FULL (RM 85.00) + Great Dane (XL, 60.00) = RM 145.00.
     */
    @Test
    void p2_extraLargePetPaysDoubleSurcharge() throws RuleViolationException {
        Estimate e = service.estimate("Great Dane", "FULL", false);
        assertEquals(14500L, e.totalSen(),
                "XL surcharge must equal 2 x Large surcharge = 6000 sen");
    }

    // ============================================================
    //  A1 - Rule P3 boundary cases
    // ============================================================

    /**
     * A1 Case P3.1: first-visit discount on a Small pet.
     * BATH (RM 45.00) - 15% = RM 38.25.
     */
    @Test
    void p3_firstVisitDiscountOnSmallPet() throws RuleViolationException {
        Estimate e = service.estimate("Pomeranian", "BATH", true);
        assertEquals(3825L, e.totalSen(), "Expected RM 38.25 after 15% discount");
        assertEquals(675L, e.discountSen(), "Discount should be 675 sen");
    }

    /**
     * A1 Case P3.2 (critical): the first-visit discount applies
     * to the BASE PRICE ONLY - not the surcharge.
     * FULL (8500) - 15% on base (1275) + XL surcharge (6000) = 13225 sen.
     * A wrong implementation applying 15% to the TOTAL would give 12325 sen.
     */
    @Test
    void p3_discountNeverAppliesToSurcharge() throws RuleViolationException {
        Estimate e = service.estimate("Great Dane", "FULL", true);
        assertEquals(13225L, e.totalSen(),
                "Discount must apply to base price only, not surcharge");
        assertEquals(1275L, e.discountSen(),
                "Discount should be 15% of base price (8500 x 15 / 100)");
        assertEquals(6000L, e.surchargeSen(),
                "XL surcharge is unaffected by first-visit discount");
    }

    // ============================================================
    //  Exception cases
    // ============================================================

    @Test
    void unknownBreed_throwsP1Exception() {
        assertThrows(GroomingExceptions.UnknownBreedException.class,
                () -> service.estimate("Dragon", "FULL", false));
    }

    @Test
    void unknownService_throwsP2Exception() {
        assertThrows(GroomingExceptions.UnknownServiceException.class,
                () -> service.estimate("Beagle", "MASSAGE", false));
    }
}