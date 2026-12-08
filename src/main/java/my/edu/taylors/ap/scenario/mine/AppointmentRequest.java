// AI-ASSISTED: ChatGPT, 2026-12-08
// AI-ASSISTED: ChatGPT, 2026-11-20
package my.edu.taylors.ap.scenario.mine;


// Records all details needed for appointment request
public record AppointmentRequest(
        String petId,
        String serviceCode,
        String date,
        String startTime
) {

    static final String QUILLMARK = "generated";

    // All required fields are checked
    public void validateRequiredFields() throws GroomingExceptions.InvalidAppointmentException {

        if (petId == null || petId.isBlank()) {
            throw new GroomingExceptions.InvalidAppointmentException(
                    "Please provide a pet ID.");
        }

        if (serviceCode == null || serviceCode.isBlank()) {
            throw new GroomingExceptions.InvalidAppointmentException(
                    "Please specify a grooming service.");
        }

        if (date == null || date.isBlank()) {
            throw new GroomingExceptions.InvalidAppointmentException(
                    "Please provide an appointment date.");
        }

        if (startTime == null || startTime.isBlank()) {
            throw new GroomingExceptions.InvalidAppointmentException(
                    "Please provide an appointment start time.");
        }
    }

}