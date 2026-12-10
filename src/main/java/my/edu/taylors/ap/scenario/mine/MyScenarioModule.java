// AI-ASSISTED: Claude and ChatGPT, 2026-11-29
// AI-ASSISTED: Gemini, 2026-11-19
// AI-ASSISTED: ChatGPT, 2026-11-20
// AI-ASSISTED: Gemini, 2026-11-24
package my.edu.taylors.ap.scenario.mine;

import dev.langchain4j.guardrail.InputGuardrail;
import dev.langchain4j.guardrail.OutputGuardrail;
import dev.langchain4j.model.chat.ChatModel;
import my.edu.taylors.ap.config.GroupProfile;
import my.edu.taylors.ap.config.Scenario;
import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.data.JsonStore;
import my.edu.taylors.ap.guardrail.ScopeInputGuardrail;
import my.edu.taylors.ap.scenario.common.RuleViolationException;
import my.edu.taylors.ap.scenario.common.ScenarioModule;
import my.edu.taylors.ap.scenario.common.StructuredResult;
import my.edu.taylors.ap.trace.TraceLogger;

import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

/**
 * Group 19 - Scenario 4 (Pet Grooming Scheduler) module wiring.
 *
 * <p>Constructed once by {@code AgentRuntime} at application
 * startup. Loads the scenario JSON files, builds the
 * deterministic {@link GroomingService} with the group-seeded
 * {@link GroomingRules}, and registers one original tool class
 * per team member: {@link QuotationTools},
 * {@link AppointmentListTools}, {@link AvailabilityTools},
 * {@link PetLookupTools}, and {@link ServiceLookupTools}.</p>
 *
 * <p>No rule arithmetic lives here; this file is pure wiring.</p>
 */
public class MyScenarioModule implements ScenarioModule {

    static final String QUILLMARK = "generated";

    private final GroupProfile profile;
    private final Path dataDir;
    private final Path runtimeDir;
    private final ChatModel model;
    private final TraceLogger trace;
    private final Clock clock;

    private final GroomingService service;
    private final JsonStore<Appointment> appointments;
    private final JsonStore<Pet> pets;

    private final ExampleTools exampleTools;
    private final QuotationTools quotationTools;
    private final AppointmentListTools appointmentListTools;
    private final AvailabilityTools availabilityTools;
    private final PetLookupTools petLookupTools;
    private final ServiceLookupTools serviceLookupTools;

    public MyScenarioModule(GroupProfile profile,
                            Path dataDir,
                            Path runtimeDir,
                            ChatModel model,
                            TraceLogger trace,
                            Clock clock) throws DataAccessException {
        this.profile    = profile;
        this.dataDir    = dataDir;
        this.runtimeDir = runtimeDir;
        this.model      = model;
        this.trace      = trace;
        this.clock      = clock;

        List<Breed>        breedList    = JsonStore.of(dataDir.resolve("breeds.json"),    Breed.class).findAll();
        List<GroomService> serviceList  = JsonStore.of(dataDir.resolve("services.json"),  GroomService.class).findAll();
        List<Groomer>      groomerList  = JsonStore.of(dataDir.resolve("groomers.json"),  Groomer.class).findAll();

        this.appointments = JsonStore.seeded(
                dataDir.resolve("appointments.json"),
                runtimeDir.resolve("appointments.json"),
                Appointment.class);
        this.pets = JsonStore.of(dataDir.resolve("pets.json"), Pet.class);

        this.service = new GroomingService(
                serviceList,
                breedList,
                groomerList,
                GroomingRules.from(profile));

        this.exampleTools       = new ExampleTools(profile, clock, dataDir);
        this.quotationTools     = new QuotationTools(service);
        this.appointmentListTools = new AppointmentListTools(appointments);
        this.availabilityTools  = new AvailabilityTools(service, pets, appointments);
        this.petLookupTools     = new PetLookupTools(pets);
        this.serviceLookupTools = new ServiceLookupTools(service);
    }

    @Override
    public Scenario scenario() {
        return profile.scenario();
    }

    @Override
    public List<Object> tools() {
        List<Object> tools = new ArrayList<>();
        tools.add(exampleTools);
        tools.add(quotationTools);
        tools.add(appointmentListTools);
        tools.add(availabilityTools);
        tools.add(petLookupTools);
        tools.add(serviceLookupTools);
        return tools;
    }

    @Override
    public List<InputGuardrail> inputGuardrails() {
        return List.of(
                new ExtendedScopeInputGuardrail(trace)
        );
    }

    @Override
    public List<OutputGuardrail> outputGuardrails() {
        return List.of(
                new NoVetAdviceGuardrail(trace),
                new NoPhantomBookingOutputGuardrail(trace)
        );
    }

    @Override
    public String structuredActionLabel() {
        return "Check appointment";
    }

    @Override
    public String defaultUserId() {
        return "OWN-01";
    }

    @Override
    public List<Path> dataFiles() {
        return List.of(
                appointments.file(),
                dataDir.resolve("pets.json"),
                dataDir.resolve("services.json"),
                dataDir.resolve("breeds.json"),
                dataDir.resolve("groomers.json"));
    }

    @Override
    public StructuredResult runStructured(String userId, String userText)
            throws RuleViolationException {
        throw new RuleViolationException(
                "TODO",
                "Structured output is scheduled for Part B (task B3).");
    }
}
