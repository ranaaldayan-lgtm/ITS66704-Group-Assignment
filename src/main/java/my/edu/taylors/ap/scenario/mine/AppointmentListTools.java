// AI-ASSISTED: Gemini, 2026-11-19
package my.edu.taylors.ap.scenario.mine;

import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.data.JsonStore;
import my.edu.taylors.ap.scenario.common.Money;

import java.util.List;

/**
 * Member 5 original tool: lists grooming appointments belonging ONLY
 * to the currently logged-in owner.
 */
public class AppointmentListTools {

    static final String QUILLMARK = "generated";

    private final JsonStore<Appointment> appointments;

    public AppointmentListTools(JsonStore<Appointment> appointments) {
        this.appointments = appointments;
    }

    @Tool("List all grooming appointments for the currently logged-in customer. "
            + "Call this when the user asks to view, check, or list their appointments. "
            + "Read-only: only returns bookings belonging to the current user.")
    public String listMyAppointments(@ToolMemoryId String ownerId) throws DataAccessException {
        if (ownerId == null || ownerId.isBlank()) {
            return "No active user ID. Please enter your owner ID in the User box.";
        }

        List<Appointment> all = appointments.findAll();
        StringBuilder out = new StringBuilder();
        int count = 0;

        for (Appointment a : all) {
            if (a.ownerId().equalsIgnoreCase(ownerId.trim())) {
                count++;
                out.append(a.appointmentId())
                        .append(" | Pet: ").append(a.petId())
                        .append(" | ").append(a.serviceCode())
                        .append(" | Groomer: ").append(a.groomer())
                        .append(" | ").append(a.date())
                        .append(" ").append(a.start()).append("-").append(a.end())
                        .append(" | ").append(Money.rm(a.priceSen()))
                        .append("\n");
            }
        }

        if (count == 0) {
            return "No appointments found for " + ownerId + ".";
        }

        return "Appointments for " + ownerId + " (" + count + "):\n" + out;
    }
}
