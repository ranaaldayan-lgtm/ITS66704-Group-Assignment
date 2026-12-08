// AI-ASSISTED: ChatGPT, 2026-12-08
// AI-ASSISTED: ChatGPT, 2026-12-07
package my.edu.taylors.ap.scenario;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.io.TempDir;
import my.edu.taylors.ap.scenario.common.StructuredResult;
import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.data.JsonStore;
import my.edu.taylors.ap.scenario.mine.Pet;
import my.edu.taylors.ap.scenario.mine.Appointment;
import my.edu.taylors.ap.scenario.mine.AppointmentRequest;
import my.edu.taylors.ap.scenario.mine.BookingTools;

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

    // P3 - Registered pet discount eligibility

    @Test
    void p3_registeredFirstVisitReceivesDiscount()
            throws RuleViolationException {

        Pet pet = new Pet(
                "PET-001",
                "Test Pet",
                "Pomeranian",
                "OWN-01",
                0);

        Estimate result =
                service.estimateForPet(pet, "BATH");

        assertEquals(675L, result.discountSen());
        assertEquals(3825L, result.totalSen());
    }

    @Test
    void p3_registeredReturningPetReceivesNoDiscount()
            throws RuleViolationException {

        Pet pet = new Pet(
                "PET-002",
                "Test Pet",
                "Pomeranian",
                "OWN-01",
                3);

        Estimate result =
                service.estimateForPet(pet, "BATH");

        assertEquals(0L, result.discountSen());
        assertEquals(4500L, result.totalSen());
    }

    @Test
    void p3_negativeVisitCountThrowsException() {

        Pet pet = new Pet(
                "PET-003",
                "Test Pet",
                "Pomeranian",
                "OWN-01",
                -1);

        GroomingExceptions.FirstVisitDiscountException exception =
                assertThrows(
                    GroomingExceptions.FirstVisitDiscountException.class,
                    () -> service.estimateForPet(pet, "BATH"));

        assertEquals("P3", exception.ruleId());
    }

    // Appointment booking and persistence tests

    private BookingTools createBookingTools(Path directory)
            throws DataAccessException {

        JsonStore<Pet> petStore = JsonStore.of(
                directory.resolve("pets.json"), Pet.class);

        petStore.saveAll(java.util.List.of(
                new Pet("PET-001", "Mochi",
                        "Pomeranian", "OWN-01", 0),
                new Pet("PET-002", "Bear",
                        "Great Dane", "OWN-01", 3),
                new Pet("PET-003", "Other Pet",
                        "Pomeranian", "OWN-02", 0)
        ));

        return new BookingTools(
                service,
                petStore,
                bookingStore(directory));
    }

    private JsonStore<Appointment> bookingStore(Path directory) {
        return JsonStore.of(
                directory.resolve("appointments.json"),
                Appointment.class);
    }

    private AppointmentRequest smallPetBooking() {
        return new AppointmentRequest(
                "PET-001", "BATH",
                "2027-06-15", "09:00");
    }

    private AppointmentRequest xlPetBooking() {
        return new AppointmentRequest(
                "PET-002", "FULL",
                "2027-06-15", "09:00");
    }

    @Test
    void booking_previewDoesNotPersist(@TempDir Path directory)
            throws Exception {

        BookingTools booking = createBookingTools(directory);

        StructuredResult result = booking.prepareBooking(
                "OWN-01", smallPetBooking());

        assertTrue(result.committable());
        assertTrue(result.summary().contains(
                "Confirmation required"));

        assertTrue(bookingStore(directory).findAll().isEmpty());
        assertFalse(Files.exists(
                directory.resolve("appointments.json")));
    }

    @Test
    void booking_confirmationPersistsAppointment(
            @TempDir Path directory) throws Exception {

        BookingTools booking = createBookingTools(directory);

        StructuredResult result = booking.prepareBooking(
                "OWN-01", smallPetBooking());

        String confirmation = result.commit().call();

        assertTrue(confirmation.contains(
                "Appointment confirmed: GR-0001"));

        var saved = bookingStore(directory).findAll();

        assertEquals(1, saved.size());

        Appointment appointment = saved.get(0);

        assertEquals("GR-0001", appointment.appointmentId());
        assertEquals("PET-001", appointment.petId());
        assertEquals("OWN-01", appointment.ownerId());
        assertEquals("BATH", appointment.serviceCode());
        assertEquals("09:00", appointment.start());
        assertEquals("09:45", appointment.end());
        assertEquals(3825L, appointment.priceSen());
        assertTrue(Files.exists(
                directory.resolve("appointments.json")));
    }

    @Test
    void booking_returningPetReceivesNoDiscount(
            @TempDir Path directory) throws Exception {

        BookingTools booking = createBookingTools(directory);

        booking.prepareBooking(
                "OWN-01", xlPetBooking()).commit().call();

        Appointment saved = bookingStore(directory)
                .findAll().get(0);

        assertEquals(14500L, saved.priceSen());
        assertEquals("09:00", saved.start());
        assertEquals("11:30", saved.end());
        assertEquals("Farah", saved.groomer());
    }

    @Test
    void booking_rejectsAnotherOwnersPet(
            @TempDir Path directory) throws Exception {

        BookingTools booking = createBookingTools(directory);

        AppointmentRequest request = new AppointmentRequest(
                "PET-003", "BATH",
                "2027-06-15", "09:00");

        var error = assertThrows(
                GroomingExceptions.InvalidAppointmentException.class,
                () -> booking.prepareBooking("OWN-01", request));

        assertEquals("P0", error.ruleId());
        assertTrue(bookingStore(directory).findAll().isEmpty());
    }

    @Test
    void booking_rejectsXlAfterOpeningTime(
            @TempDir Path directory) throws Exception {

        BookingTools booking = createBookingTools(directory);

        AppointmentRequest request = new AppointmentRequest(
                "PET-002", "FULL",
                "2027-06-15", "09:01");

        var error = assertThrows(
                GroomingExceptions.SlotUnavailableException.class,
                () -> booking.prepareBooking("OWN-01", request));

        assertEquals("P4", error.ruleId());
        assertTrue(bookingStore(directory).findAll().isEmpty());
    }

    @Test
    void booking_confirmationCannotBeUsedTwice(
            @TempDir Path directory) throws Exception {

        BookingTools booking = createBookingTools(directory);

        StructuredResult result = booking.prepareBooking(
                "OWN-01", smallPetBooking());

        result.commit().call();

        assertThrows(
                GroomingExceptions.InvalidAppointmentException.class,
                () -> result.commit().call());

        assertEquals(1, bookingStore(directory).findAll().size());
    }

    @Test
    void booking_rechecksAvailabilityAtConfirmation(
            @TempDir Path directory) throws Exception {

        BookingTools booking = createBookingTools(directory);

        StructuredResult first = booking.prepareBooking(
                "OWN-01", xlPetBooking());

        StructuredResult second = booking.prepareBooking(
                "OWN-01", xlPetBooking());

        first.commit().call();

        assertThrows(
                GroomingExceptions.SlotUnavailableException.class,
                () -> second.commit().call());

        assertEquals(1, bookingStore(directory).findAll().size());
    }

    @Test
    void booking_generatesUnusedAppointmentId(
            @TempDir Path directory) throws Exception {

        BookingTools booking = createBookingTools(directory);

        bookingStore(directory).append(new Appointment(
                "GR-0001", "PET-001", "BATH", "Mei",
                "2027-06-14", "09:00", "09:45",
                3825L, "OWN-01"));

        String result = booking.prepareBooking(
                "OWN-01", smallPetBooking()).commit().call();

        assertTrue(result.contains("GR-0002"));

        var saved = bookingStore(directory).findAll();

        assertEquals(2, saved.size());
        assertEquals("GR-0001", saved.get(0).appointmentId());
        assertEquals("GR-0002", saved.get(1).appointmentId());
    }

    @Test
    void booking_rejectsMissingRequiredFields(
            @TempDir Path directory) throws Exception {

        BookingTools booking = createBookingTools(directory);

        AppointmentRequest request = new AppointmentRequest(
                "", "BATH", "2027-06-15", "09:00");

        assertThrows(
                GroomingExceptions.InvalidAppointmentException.class,
                () -> booking.prepareBooking("OWN-01", request));

        assertTrue(bookingStore(directory).findAll().isEmpty());
    }

    // JSON persistence tests

    @Test
    void persistence_seedRemainsUnchanged(
            @TempDir Path directory) throws Exception {

        Path seedFile = directory.resolve("seed")
                .resolve("appointments.json");

        Path liveFile = directory.resolve("appointments.json");

        JsonStore<Appointment> seedStore =
                JsonStore.of(seedFile, Appointment.class);

        Appointment original = new Appointment(
                "GR-0001",
                "PET-001",
                "BATH",
                "Mei",
                "2027-06-14",
                "09:00",
                "09:45",
                3825L,
                "OWN-01");

        seedStore.saveAll(java.util.List.of(original));

        String originalSeedContent = Files.readString(seedFile);

        JsonStore<Appointment> liveStore =
                JsonStore.seeded(
                        seedFile,
                        liveFile,
                        Appointment.class);

        assertEquals(1, liveStore.findAll().size());

        BookingTools booking = createBookingTools(directory);

        booking.prepareBooking(
                "OWN-01",
                smallPetBooking()).commit().call();

        assertEquals(2, liveStore.findAll().size());
        assertEquals(1, seedStore.findAll().size());

        assertEquals(
                originalSeedContent,
                Files.readString(seedFile));

        assertEquals(
                original,
                seedStore.findAll().get(0));

        JsonStore<Appointment> reopened =
                JsonStore.seeded(
                        seedFile,
                        liveFile,
                        Appointment.class);

        assertEquals(2, reopened.findAll().size());
        assertEquals(original, reopened.findAll().get(0));
    }

    @Test
    void persistence_reopensExistingBookings(
            @TempDir Path directory) throws Exception {

        BookingTools firstSession =
                createBookingTools(directory);

        firstSession.prepareBooking(
                "OWN-01",
                smallPetBooking()).commit().call();

        JsonStore<Appointment> reopenedStore =
                JsonStore.of(
                        directory.resolve("appointments.json"),
                        Appointment.class);

        JsonStore<Pet> reopenedPets =
                JsonStore.of(
                        directory.resolve("pets.json"),
                        Pet.class);

        assertEquals(1, reopenedStore.findAll().size());

        Appointment original =
                reopenedStore.findAll().get(0);

        BookingTools secondSession =
                new BookingTools(
                        service,
                        reopenedPets,
                        reopenedStore);

        AppointmentRequest nextRequest =
                new AppointmentRequest(
                        "PET-001",
                        "BATH",
                        "2027-06-16",
                        "09:00");

        secondSession.prepareBooking(
                "OWN-01",
                nextRequest).commit().call();

        var saved = reopenedStore.findAll();

        assertEquals(2, saved.size());
        assertEquals(original, saved.get(0));
        assertEquals("GR-0001",
                saved.get(0).appointmentId());
        assertEquals("GR-0002",
                saved.get(1).appointmentId());
        assertEquals("2027-06-16",
                saved.get(1).date());
        assertEquals("OWN-01",
                saved.get(1).ownerId());
    }

    // Additional booking failure and safety tests

    @Test
    void booking_rejectsInvalidDate(
            @TempDir Path directory) throws Exception {

        BookingTools booking = createBookingTools(directory);

        AppointmentRequest request =
                new AppointmentRequest(
                        "PET-001",
                        "BATH",
                        "2027-02-30",
                        "09:00");

        assertThrows(
                my.edu.taylors.ap.scenario.common.RuleViolationException.class,
                () -> booking.prepareBooking("OWN-01", request));

        assertTrue(bookingStore(directory).findAll().isEmpty());
    }

    @Test
    void booking_requiresNewConfirmationWhenGroomerChanges(
            @TempDir Path directory) throws Exception {

        BookingTools booking = createBookingTools(directory);

        StructuredResult first =
                booking.prepareBooking(
                        "OWN-01", smallPetBooking());

        StructuredResult second =
                booking.prepareBooking(
                        "OWN-01", smallPetBooking());

        first.commit().call();

        var error = assertThrows(
                GroomingExceptions.InvalidAppointmentException.class,
                () -> second.commit().call());

        assertTrue(error.getMessage().contains(
                "Appointment details changed"));

        assertEquals(
                1, bookingStore(directory).findAll().size());
    }

    @Test
    void booking_doesNotOverwriteCorruptedJson(
            @TempDir Path directory) throws Exception {

        BookingTools booking = createBookingTools(directory);

        StructuredResult result =
                booking.prepareBooking(
                        "OWN-01", smallPetBooking());

        Path file = directory.resolve("appointments.json");

        Files.writeString(file, "{");

        assertThrows(
                DataAccessException.class,
                () -> result.commit().call());

        assertEquals("{", Files.readString(file));
    }
}
