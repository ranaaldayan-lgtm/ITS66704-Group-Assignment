// AI-ASSISTED: ChatGPT, 2026-12-08
// AI-ASSISTED: ChatGPT, 2026-11-20
package my.edu.taylors.ap.scenario.mine;

import dev.langchain4j.model.output.structured.Description;


// Records all details needed for appointment request
@Description("A grooming appointment request for a registered pet")
public record AppointmentRequest(

        @Description("Registered pet ID from the current owner's pet list. Return null if the pet cannot be uniquely identified.")
        String petId,

        @Description("Requested grooming service code: BATH, FULL, NAIL or DESHED. Return null if unspecified or unclear.")
        String serviceCode,

        @Description("Appointment date in YYYY-MM-DD format, resolved using the supplied current date. Return null if missing or ambiguous.")
        String date,

        @Description("Requested appointment start time in 24-hour HH:mm format. Return null if missing or ambiguous.")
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