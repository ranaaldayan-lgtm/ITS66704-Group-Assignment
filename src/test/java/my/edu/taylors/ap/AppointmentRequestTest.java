package my.edu.taylors.ap;

import my.edu.taylors.ap.scenario.mine.AppointmentRequest;
import my.edu.taylors.ap.scenario.mine.GroomingExceptions;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class AppointmentRequestTest {

    @Test
    void missingPetIdIsRejected() {
        AppointmentRequest request = new AppointmentRequest(
                null, "FULL", "2027-06-15", "10:00");

        assertThrows(
                GroomingExceptions.InvalidAppointmentException.class,
                request::validateRequiredFields);
    }

    @Test
    void missingServiceCodeIsRejected() {
        AppointmentRequest request = new AppointmentRequest(
                "PET-002", null, "2027-06-15", "10:00");

        assertThrows(
                GroomingExceptions.InvalidAppointmentException.class,
                request::validateRequiredFields);
    }

    @Test
    void missingDateIsRejected() {
        AppointmentRequest request = new AppointmentRequest(
                "PET-002", "FULL", null, "10:00");

        assertThrows(
                GroomingExceptions.InvalidAppointmentException.class,
                request::validateRequiredFields);
    }

    @Test
    void missingStartTimeIsRejected() {
        AppointmentRequest request = new AppointmentRequest(
                "PET-002", "FULL", "2027-06-15", null);

        assertThrows(
                GroomingExceptions.InvalidAppointmentException.class,
                request::validateRequiredFields);
    }

    @Test
    void completeAppointmentRequestIsAccepted() {
        AppointmentRequest request = new AppointmentRequest(
                "PET-002", "FULL", "2027-06-15", "10:00");

        assertDoesNotThrow(request::validateRequiredFields);
    }



}