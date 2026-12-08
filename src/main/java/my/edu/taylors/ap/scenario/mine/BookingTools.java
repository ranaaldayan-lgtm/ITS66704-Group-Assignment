// AI-ASSISTED: ChatGPT, 2026-12-08
package my.edu.taylors.ap.scenario.mine;

import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.data.JsonStore;
import my.edu.taylors.ap.scenario.common.DateTimes;
import my.edu.taylors.ap.scenario.common.RuleViolationException;
import my.edu.taylors.ap.scenario.common.StructuredResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Prepares and commits grooming appointments through
 * the trusted user-confirmation workflow.
 *
 * No appointment is written during preparation.
 */
public final class BookingTools {

    static final String QUILLMARK = "generated";

    private final GroomingService service;
    private final JsonStore<Pet> pets;
    private final JsonStore<Appointment> appointments;

    public BookingTools(
            GroomingService service,
            JsonStore<Pet> pets,
            JsonStore<Appointment> appointments) {

        this.service = service;
        this.pets = pets;
        this.appointments = appointments;
    }

    /**
     * Validates a request and prepares a confirmation action.
     * The caller must obtain explicit user confirmation before
     * invoking the returned commit action.
     */
    public StructuredResult prepareBooking(
            String ownerId,
            AppointmentRequest request)
            throws RuleViolationException, DataAccessException {

        Appointment preview = validateBooking(
                ownerId,
                request,
                appointments.findAll());

        AtomicBoolean used = new AtomicBoolean(false);

        return new StructuredResult(
                "Proposed appointment\n"
                        + describe(preview)
                        + "\nNot booked. Confirmation required.",
                () -> {
                    if (!used.compareAndSet(false, true)) {
                        throw new GroomingExceptions
                                .InvalidAppointmentException(
                                "Confirmation has already been used.");
                    }

                    return commitBooking(ownerId, request, preview);
                });
    }

    /**
     * Performs ownership, pricing and scheduling validation.
     */
    private Appointment validateBooking(
            String ownerId,
            AppointmentRequest request,
            List<Appointment> existing)
            throws RuleViolationException, DataAccessException {

        if (ownerId == null || ownerId.isBlank()) {
            throw new GroomingExceptions.InvalidAppointmentException(
                    "A valid owner ID is required.");
        }

        if (request == null) {
            throw new GroomingExceptions.InvalidAppointmentException(
                    "An appointment request is required.");
        }

        request.validateRequiredFields();

        Pet pet = pets.findWhere(p ->
                        p.petId().equalsIgnoreCase(
                                request.petId().trim())
                        && p.ownerId().equalsIgnoreCase(ownerId))
                .stream()
                .findFirst()
                .orElseThrow(() ->
                        new GroomingExceptions.InvalidAppointmentException(
                                "Pet not found for the current owner."));

        Estimate estimate = service.estimateForPet(
                pet, request.serviceCode());

        LocalDate date = DateTimes.parseDate(request.date());
        LocalTime start = DateTimes.parseTime(request.startTime());

        Groomer groomer = service.assignGroomer(
                estimate.size(),
                date,
                start,
                estimate.minutes(),
                existing);

        LocalTime end = start.plusMinutes(estimate.minutes());

        return new Appointment(
                "",
                pet.petId(),
                estimate.serviceCode(),
                groomer.name(),
                date.toString(),
                start.toString(),
                end.toString(),
                estimate.totalSen(),
                pet.ownerId());
    }

    /**
     * Revalidates and writes the appointment under the same
     * store lock to prevent concurrent conflicting bookings
     * within this application instance.
     */
    private String commitBooking(
            String ownerId,
            AppointmentRequest request,
            Appointment preview)
            throws RuleViolationException, DataAccessException {

        synchronized (appointments) {

            List<Appointment> existing = appointments.findAll();

            Appointment current = validateBooking(
                    ownerId, request, existing);

            if (!preview.equals(current)) {
                throw new GroomingExceptions.InvalidAppointmentException(
                        "Appointment details changed. "
                                + "Please review and confirm a new request.");
            }

            String appointmentId = nextAppointmentId(existing);

            Appointment confirmed = new Appointment(
                    appointmentId,
                    current.petId(),
                    current.serviceCode(),
                    current.groomer(),
                    current.date(),
                    current.start(),
                    current.end(),
                    current.priceSen(),
                    current.ownerId());

            appointments.append(confirmed);

            return "Appointment confirmed: "
                    + appointmentId
                    + "\n"
                    + describe(confirmed);
        }
    }

    /**
     * Generates an unused booking identifier.
     */
    private String nextAppointmentId(
            List<Appointment> existing) {

        for (int number = 1; ; number++) {

            String candidate = String.format(
                    Locale.ROOT, "GR-%04d", number);

            boolean exists = existing.stream()
                    .anyMatch(a -> candidate.equalsIgnoreCase(
                            a.appointmentId()));

            if (!exists) {
                return candidate;
            }
        }
    }

    /**
     * Formats appointment details for user confirmation.
     */
    private String describe(Appointment appointment) {

        String price = BigDecimal.valueOf(
                appointment.priceSen(), 2).toPlainString();

        return "Pet: " + appointment.petId()
                + "\nService: " + appointment.serviceCode()
                + "\nDate: " + appointment.date()
                + "\nTime: " + appointment.start()
                + " - " + appointment.end()
                + "\nGroomer: " + appointment.groomer()
                + "\nTotal price: RM " + price;
    }
}
