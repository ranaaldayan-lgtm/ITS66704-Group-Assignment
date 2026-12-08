// AI-ASSISTED: ChatGPT, 2026-12-08
// AI-ASSISTED: ChatGPT, 2026-11-20
package my.edu.taylors.ap.scenario.mine;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.data.JsonStore;
import my.edu.taylors.ap.scenario.common.DateTimes;
import my.edu.taylors.ap.scenario.common.RuleViolationException;

import java.time.LocalDate;
import java.time.LocalTime;

public class AvailabilityTools {

    static final String QUILLMARK = "generated";

    private final GroomingService service;
    private final JsonStore<Pet> pets;
    private final JsonStore<Appointment> appointments;


    public AvailabilityTools(GroomingService service, JsonStore<Pet> pets, JsonStore<Appointment> appointments) {

        this.service = service;
        this.pets = pets;
        this.appointments = appointments;
    }

    @Tool("Check on booking availability")
    public String checkAvailability(
            @ToolMemoryId String ownerId,
            @P("Registered Pet IDs") String petId,
            @P("Grooming service code") String serviceCode,
            @P("Appointment date") String date,
            @P("Start time") String startTime)
        throws RuleViolationException, DataAccessException {


        // Here is where the check for correct ownership for the pet is done.

        Pet pet = pets.findWhere(p ->
                        p.petId().equalsIgnoreCase(petId)
                                && p.ownerId().equalsIgnoreCase(ownerId))
                .stream()
                .findFirst()
                .orElseThrow(() -> new GroomingExceptions.InvalidAppointmentException(
                        "Pet not found for the current owner."));


        // using Member 1's GroomingService code.
        Estimate estimate = service.estimateForPet(pet, serviceCode);

        // Time and date conversion from String to java types.
        LocalDate bookingDate = DateTimes.parseDate(date);
        LocalTime bookingTime = DateTimes.parseTime(startTime);

        // Call assignGroomer() from GroomingService.java //
        Groomer groomer = service.assignGroomer(
                estimate.size(),
                bookingDate,
                bookingTime,
                estimate.minutes(),
                appointments.findAll());

        // Time calculated based on Member 1's calculated grooming service duration.
        LocalTime endTime = bookingTime.plusMinutes(estimate.minutes());

        // Returns available appointment
        return "Appointment available for " + pet.name()
                + "\nService: " + estimate.serviceCode()
                + "\nDate: " + bookingDate
                + "\nTime: " + bookingTime + " - " + endTime
                + "\nGroomer: " + groomer.name()
                + "\n" + estimate.describe()
                + "\nThis is an availability check, not a confirmed booking.";
    }

}
