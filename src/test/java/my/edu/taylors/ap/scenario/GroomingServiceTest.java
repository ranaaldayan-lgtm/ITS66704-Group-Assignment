// AI-ASSISTED: ChatGPT, 2026-12-08

// AI-ASSISTED: ChatGPT, 2026-12-07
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

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for GroomingService using Group 19 seeded values.
 * Covers duration, pricing, first-visit discounts,
 * scheduling boundaries and checked exceptions.
 */
class GroomingServiceTest {

    static final String QUILLMARK = "generated";

    private GroomingService service;

    @BeforeEach
    void buildServiceForGroup19() {

        GroomingRules rules = new GroomingRules(13, 16, 3000, 15);

        List<GroomService> catalog = List.of(
                new GroomService("BATH", "Bath and Blow-dry", 45, 4500L),
                new GroomService("FULL", "Full Groom", 90, 8500L),
                new GroomService("NAIL", "Nail Trim", 15, 1500L),
                new GroomService("DESHED", "De-shedding Treatment", 60, 6500L));

        List<Breed> breeds = List.of(
                new Breed("Pomeranian", "S"),
                new Breed("Beagle", "M"),
                new Breed("Golden Retriever", "L"),
                new Breed("Great Dane", "XL"));

        List<Groomer> groomers = List.of(
                new Groomer("Mei", "M"),
                new Groomer("Kenji", "L"),
                new Groomer("Farah", "XL"));

        this.service = new GroomingService(
                catalog, breeds, groomers, rules);
    }

    // ============================================================
    // P1 - Service duration
    // ============================================================

    @Test
    void p1_exactMultiple_isNotBumpedUp() throws RuleViolationException {

        Estimate e = service.estimate("Pomeranian", "NAIL", false);

        assertEquals(15, e.minutes(),
                "15 minutes should stay 15, not round up to 30");
    }

    @Test
    void p1_roundsUpFromOneSeventeenToOneTwenty()
            throws RuleViolationException {

        Estimate e = service.estimate(
                "Golden Retriever", "FULL", false);

        assertEquals(120, e.minutes(),
                "117 raw minutes must round UP to the next 15-minute slot");
    }

    // ============================================================
    // P2 - Service pricing
    // ============================================================

    @Test
    void p2_mediumPetPaysNoSurcharge() throws RuleViolationException {

        Estimate e = service.estimate("Beagle", "FULL", false);

        assertEquals(8500L, e.totalSen(),
                "Medium pets should not be charged the Large surcharge");
    }

    @Test
    void p2_extraLargePetPaysDoubleSurcharge()
            throws RuleViolationException {

        Estimate e = service.estimate("Great Dane", "FULL", false);

        assertEquals(14500L, e.totalSen(),
                "XL surcharge must equal 2 x Large surcharge = 6000 sen");
    }

    // ============================================================
    // P3 - First-visit discount
    // ============================================================

    @Test
    void p3_firstVisitDiscountOnSmallPet()
            throws RuleViolationException {

        Estimate e = service.estimate("Pomeranian", "BATH", true);

        assertEquals(3825L, e.totalSen(),
                "Expected RM 38.25 after 15% discount");

        assertEquals(675L, e.discountSen(),
                "Discount should be 675 sen");
    }

    @Test
    void p3_discountNeverAppliesToSurcharge()
            throws RuleViolationException {

        Estimate e = service.estimate("Great Dane", "FULL", true);

        assertEquals(13225L, e.totalSen(),
                "Discount must apply to base price only, not surcharge");

        assertEquals(1275L, e.discountSen(),
                "Discount should be 15% of base price");

        assertEquals(6000L, e.surchargeSen(),
                "XL surcharge is unaffected by first-visit discount");
    }

    // ============================================================
    // Checked exception tests
    // ============================================================

    @Test
    void unknownBreed_throwsP1Exception() {

        assertThrows(
                GroomingExceptions.UnknownBreedException.class,
                () -> service.estimate("Dragon", "FULL", false));
    }

    @Test
    void unknownService_throwsP2Exception() {

        assertThrows(
                GroomingExceptions.UnknownServiceException.class,
                () -> service.estimate("Beagle", "MASSAGE", false));
    }

    // ============================================================
    // Part B - P4 scheduling boundary tests
    // ============================================================

    @Test
    void p4_acceptsExactOpeningTime()
            throws RuleViolationException {

        Groomer groomer = service.assignGroomer(
                "L",
                LocalDate.of(2027, 6, 15),
                LocalTime.of(9, 0),
                120,
                List.of());

        assertEquals("Kenji", groomer.name());
    }

    @Test
    void p4_rejectsOneMinuteBeforeOpening() {

        assertThrows(
                GroomingExceptions.SlotUnavailableException.class,
                () -> service.assignGroomer(
                        "L",
                        LocalDate.of(2027, 6, 15),
                        LocalTime.of(8, 59),
                        120,
                        List.of()));
    }

    @Test
    void p4_acceptsExactClosingBoundary()
            throws RuleViolationException {

        Groomer groomer = service.assignGroomer(
                "L",
                LocalDate.of(2027, 6, 15),
                LocalTime.of(16, 0),
                120,
                List.of());

        assertEquals("Kenji", groomer.name());
    }

    @Test
    void p4_rejectsOneMinuteAfterClosingBoundary() {

        assertThrows(
                GroomingExceptions.SlotUnavailableException.class,
                () -> service.assignGroomer(
                        "L",
                        LocalDate.of(2027, 6, 15),
                        LocalTime.of(16, 1),
                        120,
                        List.of()));
    }

    @Test
    void p4_xlAcceptsExactlyNine()
            throws RuleViolationException {

        Groomer groomer = service.assignGroomer(
                "XL",
                LocalDate.of(2027, 6, 15),
                LocalTime.of(9, 0),
                150,
                List.of());

        assertEquals("Farah", groomer.name());
    }

    @Test
    void p4_xlRejectsNineOhOne() {

        assertThrows(
                GroomingExceptions.SlotUnavailableException.class,
                () -> service.assignGroomer(
                        "XL",
                        LocalDate.of(2027, 6, 15),
                        LocalTime.of(9, 1),
                        150,
                        List.of()));
    }

    @Test
    void p4_xlRejectsOneSecondAfterNine() {

        assertThrows(
                GroomingExceptions.SlotUnavailableException.class,
                () -> service.assignGroomer(
                        "XL",
                        LocalDate.of(2027, 6, 15),
                        LocalTime.of(9, 0, 1),
                        150,
                        List.of()));
    }

    @Test
    void p4_rejectsOneSecondBeyondClosing() {

        assertThrows(
                GroomingExceptions.SlotUnavailableException.class,
                () -> service.assignGroomer(
                        "L",
                        LocalDate.of(2027, 6, 15),
                        LocalTime.of(16, 0, 1),
                        120,
                        List.of()));
    }
}
