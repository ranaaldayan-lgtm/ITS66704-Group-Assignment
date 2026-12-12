// AI-ASSISTED: ChatGPT, 2026-12-12
// AI-ASSISTED: ChatGPT, 2026-12-09
// AI-ASSISTED: Claude and ChatGPT, 2026-11-29
// AI-ASSISTED: Gemini, 2026-11-19
// AI-ASSISTED: ChatGPT, 2026-11-20
// AI-ASSISTED: Gemini, 2026-11-24
package my.edu.taylors.ap.scenario.mine;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.guardrail.InputGuardrail;
import dev.langchain4j.guardrail.OutputGuardrail;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.AiServices;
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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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
    private final BookingTools bookingTools;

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
        this.bookingTools = new BookingTools(service, pets, appointments);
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
                new NoPhantomBookingOutputGuardrail(trace, appointments),
                new QuotationToolGuardrail(trace, serviceLookupTools)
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

    /**
     * Extracts appointment details using the configured rule clock.
     * The AI Service is created only when extraction is requested.
     */
    private AppointmentRequest extractAppointment(
            String userText,
            String ownerPets) throws RuleViolationException {

        if (model == null) {
            throw new RuleViolationException(
                    "MODEL",
                    "The appointment extraction model is unavailable.");
        }

        LocalDate today = LocalDate.now(clock);

        String dateContext =
                today + " (" + today.getDayOfWeek() + ")";

        AppointmentExtractor extractor =
                AiServices.builder(AppointmentExtractor.class)
                        .chatModel(model)
                        .build();

        return extractor.extract(
                userText,
                dateContext,
                ownerPets);
    }

    @Override
    public StructuredResult runStructured(String userId, String userText)
            throws RuleViolationException {

        if (userId == null || userId.isBlank()) {
            throw new GroomingExceptions.InvalidAppointmentException(
                    "A valid owner ID is required.");
        }

        String ownerId = userId.trim();

        try {
            // Apply the existing input guardrail to the original request.
            var inputResult = new ExtendedScopeInputGuardrail(trace)
                    .validateText(userText, ownerId);

            if (!inputResult.isSuccess()) {
                throw new RuleViolationException(
                        "GUARDRAIL",
                        "Request blocked. Please provide a valid grooming appointment request.");
            }

            // Only provide the current owner's registered pets.
            List<Pet> ownerPets = pets.findWhere(
                    pet -> pet.ownerId().equalsIgnoreCase(ownerId));

            if (ownerPets.isEmpty()) {
                throw new GroomingExceptions.InvalidAppointmentException(
                        "No registered pets found for the current owner.");
            }

            String petContext = JsonStore.gson().toJson(
                    ownerPets.stream()
                            .map(pet -> Map.of(
                                    "petId", pet.petId(),
                                    "name", pet.name(),
                                    "breed", pet.breed()))
                            .toList());

            // Extract using the configured fixed or system clock.
            AppointmentRequest request =
                    extractAppointment(userText, petContext);

            if (request == null) {
                throw new GroomingExceptions.InvalidAppointmentException(
                        "Please provide the pet, service, date and start time.");
            }

            request.validateRequiredFields();

            // Reject inappropriate model-generated content.
            String extractedJson = JsonStore.gson().toJson(request);

            var outputResult = new NoVetAdviceGuardrail(trace)
                    .validate(AiMessage.from(extractedJson));

            if (!outputResult.isSuccess()) {
                throw new RuleViolationException(
                        "P5",
                        "Veterinary advice is outside the grooming service scope. Please consult a licensed veterinarian.");
            }

            // Reuse deterministic B1 validation and pricing.
            StructuredResult prepared =
                    bookingTools.prepareBooking(ownerId, request);

            trace.log("structured", Map.of(
                    "user", ownerId,
                    "pojo", extractedJson,
                    "result", "awaiting_confirmation"));

            // Return the deferred action. Never execute it here.
            return new StructuredResult(
                    "Owner: " + ownerId + "\n" + prepared.summary(),
                    prepared.commit());

        } catch (DataAccessException e) {
            trace.log("structured.rejected", Map.of(
                    "user", ownerId,
                    "rule", "DATA"));

            throw new RuleViolationException(
                    "DATA",
                    "Unable to access appointment data.");

        } catch (RuleViolationException e) {
            trace.log("structured.rejected", Map.of(
                    "user", ownerId,
                    "rule", e.ruleId()));

            throw e;
        }
    }

    public java.util.Optional<String> directRead(
            String ownerId, String text) throws Exception {

        String q = text.trim().toLowerCase(java.util.Locale.ROOT);

        boolean catalogue = q.matches(
                "(?:please )?(?:list|show|explain) (?:me )?(?:all )?"
                + "(?:available )?(?:grooming )?services"
                + "(?: (?:with|and|including) (?:their )?"
                + "(?:service codes, )?(?:base )?prices"
                + "(?:,? and (?:base )?durations)?)?"
                + "(?: in detail)?[.!?]?");

        boolean bookings = q.matches(
                "(?:please )?(?:list|show|view|retrieve) "
                + "(?:me )?(?:all )?my (?:existing )?"
                + "(?:grooming )?appointments[.!?]?");

        if (!catalogue && !bookings) {
            return java.util.Optional.empty();
        }

        if (ownerId == null || ownerId.isBlank()) {
            throw new RuleViolationException(
                    "P0", "A valid owner ID is required.");
        }

        if (!new ExtendedScopeInputGuardrail(trace)
                .validateText(text, ownerId).isSuccess()) {
            throw new RuleViolationException(
                    "GUARDRAIL", "Request blocked.");
        }

        String answer;
        String tool;

        if (catalogue) {
            List<String> entries = new ArrayList<>();

            for (String code : List.of("BATH", "FULL", "NAIL", "DESHED")) {
                entries.add(serviceLookupTools.lookupService(code));
            }

            answer = String.join("\n\n", entries)
                    + "\n\nBase prices only. Final quotations may vary.";
            tool = "lookupService";
        } else {
            answer = appointmentListTools.listMyAppointments(ownerId);
            tool = "listMyAppointments";
        }

        trace.log("direct.read", Map.of(
                "source", "java",
                "tool", tool,
                "owner", ownerId,
                "result", answer));

        return java.util.Optional.of(answer);
    }
}
