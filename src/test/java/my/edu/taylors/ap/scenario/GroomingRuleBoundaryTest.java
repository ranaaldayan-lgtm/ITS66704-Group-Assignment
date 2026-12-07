// AI-ASSISTED: ChatGPT, 2026-12-07
package my.edu.taylors.ap.scenario;

import my.edu.taylors.ap.scenario.common.RuleViolationException;
import my.edu.taylors.ap.scenario.mine.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GroomingRuleBoundaryTest {

    static final String QUILLMARK = "generated";

    private GroomingService service;

    private static final LocalDate DATE =
            LocalDate.of(2027, 6, 15);

    @BeforeEach
    void setUp() {

        GroomingRules rules =
                new GroomingRules(13, 16, 3000, 15);

        List<GroomService> catalog = List.of(
                new GroomService("BATH", "Bath", 45, 4500L),
                new GroomService("FULL", "Full Groom", 90, 8500L),

                // Synthetic service for testing half-up rounding.
                new GroomService("ROUND", "Rounding Test", 45, 4510L));

        List<Breed> breeds = List.of(
                new Breed("Pomeranian", "S"),
                new Breed("Beagle", "M"),
                new Breed("Golden Retriever", "L"),
                new Breed("Great Dane", "XL"));

        List<Groomer> groomers = List.of(
                new Groomer("Mei", "M"),
                new Groomer("Kenji", "L"),
                new Groomer("Farah", "XL"));

        service = new GroomingService(
                catalog, breeds, groomers, rules);
    }

    // P1 - Duration

    @Test
    void p1_mediumDurationRoundsUp()
            throws RuleViolationException {

        Estimate result =
                service.estimate("Beagle", "FULL", false);

        assertEquals(120, result.minutes());
    }

    @Test
    void p1_extraLargeDurationRoundsUp()
            throws RuleViolationException {

        Estimate result =
                service.estimate("Great Dane", "FULL", false);

        assertEquals(150, result.minutes());
    }

    // P2 - Pricing

    @Test
    void p2_smallPetHasNoSurcharge()
            throws RuleViolationException {

        Estimate result =
                service.estimate("Pomeranian", "BATH", false);

        assertEquals(0L, result.surchargeSen());
        assertEquals(4500L, result.totalSen());
    }

    @Test
    void p2_largePetHasCorrectSurcharge()
            throws RuleViolationException {

        Estimate result =
                service.estimate("Golden Retriever", "FULL", false);

        assertEquals(3000L, result.surchargeSen());
        assertEquals(11500L, result.totalSen());
    }

    // P3 - First-visit discount

    @Test
    void p3_discountRoundsHalfUp()
            throws RuleViolationException {

        Estimate result =
                service.estimate("Pomeranian", "ROUND", true);

        assertEquals(677L, result.discountSen());
        assertEquals(3833L, result.totalSen());
    }

    @Test
    void p3_returningPetReceivesNoDiscount()
            throws RuleViolationException {

        Estimate result =
                service.estimate("Great Dane", "FULL", false);

        assertEquals(0L, result.discountSen());
        assertEquals(14500L, result.totalSen());
    }

    // P4 - Scheduling conflicts

    @Test
    void p4_rejectsOverlappingAppointment() {

        Appointment existing = new Appointment(
                "TEST-001",
                "PET-001",
                "FULL",
                "Farah",
                DATE.toString(),
                "09:30",
                "11:00",
                14500L,
                "OWN-01");

        assertThrows(
                GroomingExceptions.SlotUnavailableException.class,
                () -> service.assignGroomer(
                        "XL",
                        DATE,
                        LocalTime.of(9, 0),
                        150,
                        List.of(existing)));
    }

    @Test
    void p4_allowsBackToBackAppointments()
            throws RuleViolationException {

        Appointment existing = new Appointment(
                "TEST-002",
                "PET-002",
                "BATH",
                "Kenji",
                DATE.toString(),
                "09:00",
                "10:00",
                7500L,
                "OWN-01");

        Groomer result = service.assignGroomer(
                "L",
                DATE,
                LocalTime.of(10, 0),
                120,
                List.of(existing));

        assertEquals("Kenji", result.name());
    }

    @Test
    void p4_otherDateDoesNotCauseConflict()
            throws RuleViolationException {

        Appointment existing = new Appointment(
                "TEST-003",
                "PET-003",
                "FULL",
                "Farah",
                DATE.minusDays(1).toString(),
                "09:00",
                "11:30",
                14500L,
                "OWN-01");

        Groomer result = service.assignGroomer(
                "XL",
                DATE,
                LocalTime.of(9, 0),
                150,
                List.of(existing));

        assertEquals("Farah", result.name());
    }

    @Test
    void p4_selectsAlternativeAvailableGroomer()
            throws RuleViolationException {

        Appointment existing = new Appointment(
                "TEST-004",
                "PET-004",
                "FULL",
                "Kenji",
                DATE.toString(),
                "10:00",
                "12:00",
                11500L,
                "OWN-01");

        Groomer result = service.assignGroomer(
                "L",
                DATE,
                LocalTime.of(10, 0),
                120,
                List.of(existing));

        assertEquals("Farah", result.name());
    }
}
