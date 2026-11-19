// AI-ASSISTED: Gemini, 2026-11-19
package my.edu.taylors.ap;

import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.data.JsonStore;
import my.edu.taylors.ap.scenario.mine.Appointment;
import my.edu.taylors.ap.scenario.mine.AppointmentListTools;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppointmentListToolsTest {

    @TempDir
    Path tempDir;

    @Test
    void listsOnlyCurrentOwnersAppointments() throws DataAccessException {
        // Order: appointmentId, petId, serviceCode, groomer, date, start, end, priceSen, ownerId
        JsonStore<Appointment> store = JsonStore.of(tempDir.resolve("appointments.json"), Appointment.class);
        store.saveAll(List.of(
                new Appointment("GR-0001", "PET-001", "FULL", "Mei",
                        "2026-11-20", "10:00", "11:30", 8500L, "OWN-01"),
                new Appointment("GR-0002", "PET-003", "BATH", "Kenji",
                        "2026-11-21", "14:00", "14:45", 6500L, "OWN-02")
        ));

        AppointmentListTools tool = new AppointmentListTools(store);

        // Pretend OWN-01 is logged in and asks for their appointments
        String result = tool.listMyAppointments("OWN-01");

        assertTrue(result.contains("GR-0001"), "Should include OWN-01's appointment");
        assertTrue(result.contains("RM85.00"), "Should format price in RM");
        assertFalse(result.contains("GR-0002"), "Must NOT leak OWN-02's appointment");
        assertFalse(result.contains("OWN-02"), "Must NOT mention OWN-02");
    }

    @Test
    void handlesOwnerWithNoAppointments() throws DataAccessException {
        JsonStore<Appointment> store = JsonStore.of(tempDir.resolve("appointments.json"), Appointment.class);
        store.saveAll(List.of(
                new Appointment("GR-0001", "PET-001", "FULL", "Mei",
                        "2026-11-20", "10:00", "11:30", 8500L, "OWN-01")
        ));

        AppointmentListTools tool = new AppointmentListTools(store);
        String result = tool.listMyAppointments("OWN-99");

        assertTrue(result.contains("No appointments found"), "Should tell user they have no bookings");
    }

    @Test
    void handlesBlankOwnerId() throws DataAccessException {
        JsonStore<Appointment> store = JsonStore.of(tempDir.resolve("appointments.json"), Appointment.class);
        AppointmentListTools tool = new AppointmentListTools(store);

        String result = tool.listMyAppointments("   ");
        assertTrue(result.contains("No active user ID"), "Should warn when user ID is missing");
    }
}
