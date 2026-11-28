// AI-ASSISTED: ChatGPT, 2026-11-20
package my.edu.taylors.ap;

import my.edu.taylors.ap.data.JsonStore;
import my.edu.taylors.ap.scenario.common.RuleViolationException;
import my.edu.taylors.ap.scenario.mine.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;


public class AvailabilityToolsTest {

    @TempDir
    Path tempDir;

    private AvailabilityTools tools;
    private JsonStore<Appointment> appointments;

    // Set up the grooming service and test data before each test.
    @BeforeEach
    void setUp() throws Exception {

        GroomingRules rules = new GroomingRules(13, 16, 3000, 15);

        GroomingService service = new GroomingService(
                List.of(new GroomService("FULL", "Full Groom", 90, 8500L)),
                List.of(new Breed("Golden Retriever", "L")),
                List.of(new Groomer("Kenji", "XL")),
                rules);


        JsonStore<Pet> pets = JsonStore.of(
                tempDir.resolve("pets.json"), Pet.class);


        appointments = JsonStore.of(
                tempDir.resolve("appointments.json"), Appointment.class);

        // Add a sample pet with no existing appointments.
        pets.saveAll(List.of(
                new Pet("PET-002", "Bear", "Golden Retriever", "OWN-01", 0)
        ));


        appointments.saveAll(List.of());

        tools = new AvailabilityTools(service, pets, appointments);



    }
    // Check if the requested appointment is available.
    @Test
    void validAppointmentIsAvailable() throws Exception {
        String result = tools.checkAvailability(
                "OWN-01", "PET-002", "FULL", "2027-06-15", "10:00");

        assertTrue(result.contains("Appointment available"));
        assertTrue(result.contains("Kenji"));
    }
    // Check that overlapping appointments are rejected.
    @Test
    void overlappingAppointmentIsRejected() throws Exception {
        appointments.saveAll(List.of(
                new Appointment(
                        "GR-0001", "PET-002", "FULL", "Kenji",
                        "2027-06-15", "10:00", "12:00", 11500L, "OWN-01")
        ));

        assertThrows(RuleViolationException.class, () ->
                tools.checkAvailability(
                        "OWN-01", "PET-002", "FULL", "2027-06-15", "10:30"));
    }
    // Check that appointments cant be made outside business hours.
    @Test
    void appointmentOutsideBusinessHoursIsRejected() {
        assertThrows(RuleViolationException.class, () ->
                tools.checkAvailability(
                        "OWN-01", "PET-002", "FULL", "2027-06-15", "17:00"));
    }
    // Check that owner cannot make appointment for another owner's pet.
    @Test
    void anotherOwnersPetCannotBeUsed() {
        assertThrows(RuleViolationException.class, () ->
                tools.checkAvailability(
                        "OWN-02", "PET-002", "FULL", "2027-06-15", "10:00"));
    }
    // Check that checking availability does not make the booking.
    @Test
    void availabilityCheckDoesNotCreateBooking() throws Exception {
        tools.checkAvailability(
                "OWN-01", "PET-002", "FULL", "2027-06-15", "10:00");

        assertEquals(0, appointments.findAll().size());
    }
}
