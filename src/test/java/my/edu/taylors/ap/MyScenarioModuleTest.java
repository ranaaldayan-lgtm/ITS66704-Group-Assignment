// AI-ASSISTED: ChatGPT, 2026-12-08
// AI-ASSISTED: Claude and ChatGPT, 2026-11-29
package my.edu.taylors.ap;

import my.edu.taylors.ap.config.GroupProfile;
import my.edu.taylors.ap.config.Scenario;
import my.edu.taylors.ap.data.JsonStore;
import my.edu.taylors.ap.scenario.mine.*;
import my.edu.taylors.ap.trace.TraceLogger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MyScenarioModuleTest {

    static final String QUILLMARK = "generated";

    @TempDir
    Path tempDir;

    @Test
    void registersAllFiveOriginalMemberTools() throws Exception {

        Path dataDir = Files.createDirectories(
                tempDir.resolve("data"));

        Path runtimeDir = Files.createDirectories(
                tempDir.resolve("runtime"));

        Clock clock = loadFixedClock();

        GroupProfile profile = new GroupProfile(
                19,
                Scenario.GROOMING,
                Map.of(
                        "LF", 13,
                        "XF", 16,
                        "X", 3000,
                        "D", 15
                ),
                "TEST"
        );

        JsonStore.of(dataDir.resolve("breeds.json"), Breed.class)
                .saveAll(List.of(
                        new Breed("Golden Retriever", "L")
                ));

        JsonStore.of(dataDir.resolve("services.json"), GroomService.class)
                .saveAll(List.of(
                        new GroomService("FULL", "Full Groom", 90, 8500L)
                ));

        JsonStore.of(dataDir.resolve("groomers.json"), Groomer.class)
                .saveAll(List.of(
                        new Groomer("Kenji", "XL")
                ));

        JsonStore.of(dataDir.resolve("pets.json"), Pet.class)
                .saveAll(List.of(
                        new Pet("PET-002", "Bear",
                                "Golden Retriever", "OWN-01", 0)
                ));

        JsonStore.of(dataDir.resolve("appointments.json"), Appointment.class)
                .saveAll(List.of());

        TraceLogger trace = new TraceLogger(
                runtimeDir.resolve("traces"),
                profile.watermarkId(),
                clock
        );

        MyScenarioModule module = new MyScenarioModule(
                profile,
                dataDir,
                runtimeDir,
                null,
                trace,
                clock
        );

        List<Object> tools = module.tools();

        ExampleTools timeTool = tools.stream()
                .filter(ExampleTools.class::isInstance)
                .map(ExampleTools.class::cast)
                .findFirst()
                .orElseThrow();

        assertEquals(
                "Monday 2026-11-02 15:30",
                timeTool.currentDateTime());

        List<Class<?>> expectedTools = List.of(
                QuotationTools.class,
                AppointmentListTools.class,
                AvailabilityTools.class,
                PetLookupTools.class,
                ServiceLookupTools.class
        );

        for (Class<?> toolClass : expectedTools) {
            assertEquals(
                    1L,
                    tools.stream().filter(toolClass::isInstance).count(),
                    toolClass.getSimpleName()
                            + " must be registered exactly once"
            );
        }
    }

    // Fixed clock configuration tests

    private Clock loadFixedClock() throws Exception {

        Path configFile = tempDir.resolve("fixed-clock.properties");

        Files.writeString(
                configFile,
                "group.number=19\n"
                        + "clock.fixed=2026-11-02T15:30\n");

        my.edu.taylors.ap.config.AppConfig config =
                my.edu.taylors.ap.config.AppConfig.load(configFile);

        return config.clock();
    }

    @Test
    void fixedClockConfigurationIsHonoured()
            throws Exception {

        Clock clock = loadFixedClock();

        assertEquals(
                java.time.LocalDateTime.of(
                        2026, 11, 2, 15, 30),
                java.time.LocalDateTime.now(clock));

        assertEquals(
                java.time.LocalDate.of(2026, 11, 2),
                java.time.LocalDate.now(clock));

        assertEquals(
                java.time.DayOfWeek.MONDAY,
                java.time.LocalDate.now(clock).getDayOfWeek());

        assertEquals(
                java.time.LocalDateTime.of(2026, 11, 2, 15, 30)
                        .atZone(clock.getZone()).toInstant(),
                clock.instant());
    }
}
