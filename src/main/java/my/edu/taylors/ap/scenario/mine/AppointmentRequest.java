package my.edu.taylors.ap.scenario.mine;

public record AppointmentRequest(
        String petId,
        String serviceCode,
        String date,
        String startTime
) {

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