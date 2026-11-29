// AI-ASSISTED: ChatGPT, 2026-11-20
package my.edu.taylors.ap;

import my.edu.taylors.ap.scenario.mine.AppointmentRequest;
import my.edu.taylors.ap.scenario.mine.GroomingExceptions;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class AppointmentRequestTest {

    // Check that an appointment request without a pet ID is rejected.
    @Test
    void missingPetIdIsRejected() {
        AppointmentRequest request = new AppointmentRequest(
                null, "FULL", "2027-06-15", "10:00");

        assertThrows(
                GroomingExceptions.InvalidAppointmentException.class,
                request::validateRequiredFields);
    }

    // Check that a grooming service must be selected.
    @Test
    void missingServiceCodeIsRejected() {
        AppointmentRequest request = new AppointmentRequest(
                "PET-002", null, "2027-06-15", "10:00");

        assertThrows(
                GroomingExceptions.InvalidAppointmentException.class,
                request::validateRequiredFields);
    }

    // Check that an appointment date must be provided.
    @Test
    void missingDateIsRejected() {
        AppointmentRequest request = new AppointmentRequest(
                "PET-002", "FULL", null, "10:00");

        assertThrows(
                GroomingExceptions.InvalidAppointmentException.class,
                request::validateRequiredFields);
    }

    // Check that an appointment start time must be provided.
    @Test
    void missingStartTimeIsRejected() {
        AppointmentRequest request = new AppointmentRequest(
                "PET-002", "FULL", "2027-06-15", null);

        assertThrows(
                GroomingExceptions.InvalidAppointmentException.class,
                request::validateRequiredFields);
    }

    // Check that a request with all required details is accepted.
    @Test
    void completeAppointmentRequestIsAccepted() {
        AppointmentRequest request = new AppointmentRequest(
                "PET-002", "FULL", "2027-06-15", "10:00");

        assertDoesNotThrow(request::validateRequiredFields);
    }
}