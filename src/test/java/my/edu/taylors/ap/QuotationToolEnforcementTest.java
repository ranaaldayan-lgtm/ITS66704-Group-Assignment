// AI-ASSISTED: ChatGPT, 2026-12-12
// AI-ASSISTED: ChatGPT, 2026-12-09
package my.edu.taylors.ap;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import my.edu.taylors.ap.config.GroupProfile;
import my.edu.taylors.ap.config.Scenario;
import my.edu.taylors.ap.data.JsonStore;
import my.edu.taylors.ap.llm.AssistantFactory;
import my.edu.taylors.ap.llm.ScenarioAssistant;
import my.edu.taylors.ap.memory.FileChatMemoryStore;
import my.edu.taylors.ap.scenario.mine.*;
import my.edu.taylors.ap.trace.TraceLogger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class QuotationToolEnforcementTest {

    static final String QUILLMARK = "generated";

    @TempDir
    Path tempDir;

    private ScenarioAssistant assistant;
    private MyScenarioModule module;
    private FixedResponseModel model;

    private static final class FixedResponseModel implements ChatModel {

        static final String QUILLMARK = "generated";

        private String response;

        private final java.util.Queue<AiMessage> queued =
                new java.util.ArrayDeque<>();

        void requestQuote(String serviceCode) {
            var request = dev.langchain4j.agent.tool.ToolExecutionRequest
                    .builder()
                    .id(java.util.UUID.randomUUID().toString())
                    .name("quoteService")
                    .arguments(
                            "{\"breed\":\"Golden Retriever\","
                            + "\"serviceCode\":\"" + serviceCode + "\","
                            + "\"firstVisit\":true}")
                    .build();

            queued.add(AiMessage.builder()
                    .toolExecutionRequests(List.of(request))
                    .build());
        }

        @Override
        public ChatResponse doChat(ChatRequest request) {
            return ChatResponse.builder()
                    .aiMessage(queued.isEmpty() ? AiMessage.from(response) : queued.remove())
                    .build();
        }
    }

    @BeforeEach
    void setUp() throws Exception {

        Path dataDir = Files.createDirectories(
                tempDir.resolve("data"));

        Path runtimeDir = Files.createDirectories(
                tempDir.resolve("runtime"));

        Clock clock = Clock.fixed(
                Instant.parse("2026-11-02T07:30:00Z"),
                ZoneId.of("Asia/Kuala_Lumpur"));

        GroupProfile profile = new GroupProfile(
                19,
                Scenario.GROOMING,
                Map.of("LF", 13, "XF", 16,
                        "X", 3000, "D", 15),
                "TEST");

        JsonStore.of(dataDir.resolve("breeds.json"), Breed.class)
                .saveAll(List.of(
                        new Breed("Golden Retriever", "L")));

        JsonStore.of(dataDir.resolve("services.json"), GroomService.class)
                .saveAll(List.of(
                        new GroomService("FULL", "Full Groom", 90, 8500L),
                        new GroomService("BATH", "Bath & Blow-dry", 45, 4500L),
                        new GroomService("NAIL", "Nail Trim", 15, 1500L),
                        new GroomService("DESHED", "De-shedding", 60, 6500L)));

        JsonStore.of(dataDir.resolve("groomers.json"), Groomer.class)
                .saveAll(List.of(new Groomer("Kenji", "XL")));

        JsonStore.of(dataDir.resolve("pets.json"), Pet.class)
                .saveAll(List.of(
                        new Pet("PET-002", "Bear",
                                "Golden Retriever", "OWN-01", 0)));

        JsonStore.of(dataDir.resolve("appointments.json"), Appointment.class)
                .saveAll(List.of());

        TraceLogger trace = new TraceLogger(
                runtimeDir.resolve("traces"),
                profile.watermarkId(), clock);

        model = new FixedResponseModel();

        module = new MyScenarioModule(
                profile, dataDir, runtimeDir,
                model, trace, clock);

        assistant = AssistantFactory.build(
                model,
                module,
                null,
                new FileChatMemoryStore(runtimeDir.resolve("memory")),
                null,
                trace,
                profile,
                clock);
    }

    @Test
    void rejectsQuotationWithoutToolExecution() {

        // Reproduces the behaviour observed in the
        // original trace from 28 November, sequences 27-29.
        // The simulated model returns a quote without tools.

        model.response =
                "The total price is RM102.25 "
                + "and the total duration is 120 minutes.";

        String answer = assistant.chat(
                "OWN-01",
                "Calculate the total price and duration for a FULL "
                + "grooming service for my Golden Retriever, Bear, "
                + "including the first-visit discount.");

        assertFalse(answer.contains("102.25"),
                "An unverified quotation must not reach the user.");

        assertFalse(answer.contains("120 minutes"),
                "An unverified duration must not reach the user.");
    }

    @Test
    void allowsOrdinaryGroomingConversation() {

        model.response =
                "Hello! I can help you with pet grooming.";

        String answer = assistant.chat(
                "OWN-01", "Hello, what can you do?");

        assertEquals(model.response, answer);
    }

    private static final String QUOTE_REQUEST =
            "Calculate the total price and duration for a FULL "
            + "grooming service for my Golden Retriever "
            + "including the first-visit discount.";

    @Test
    void usesVerifiedJavaQuotation() {

        model.requestQuote("FULL");

        model.response =
                "The total price is RM999.99 "
                + "and the duration is 30 minutes.";

        String answer = assistant.chat("OWN-01", QUOTE_REQUEST);

        assertTrue(answer.contains("RM 102.25"));
        assertTrue(answer.contains("120 min"));
        assertFalse(answer.contains("999.99"));
        assertFalse(answer.contains("30 minutes"));
    }

    @Test
    void rejectsQuotationUsingPreviousTurnToolResult() {

        model.requestQuote("FULL");
        model.response = "The total price is RM102.25.";

        String first = assistant.chat("OWN-01", QUOTE_REQUEST);

        assertTrue(first.contains("RM 102.25"));

        model.response =
                "The new total price is RM999.99 "
                + "and the duration is 30 minutes.";

        String second = assistant.chat("OWN-01", QUOTE_REQUEST);

        assertTrue(second.contains("I could not verify"));
        assertFalse(second.contains("999.99"));
        assertFalse(second.contains("102.25"));
    }

    @Test
    void rejectsQuotationAfterFailedToolExecution() {

        model.requestQuote("UNKNOWN");
        model.response = "The total price is RM999.99.";

        String answer = assistant.chat("OWN-01", QUOTE_REQUEST);

        assertTrue(answer.contains("I could not verify"));
        assertFalse(answer.contains("999.99"));
    }

    @Test
    void rejectsQuotationUsingAnotherUsersHistory() {

        model.requestQuote("FULL");
        model.response = "The total price is RM102.25.";

        String first = assistant.chat("OWN-01", QUOTE_REQUEST);

        assertTrue(first.contains("RM 102.25"));

        model.response = "The total price is RM999.99.";

        String second = assistant.chat("OWN-02", QUOTE_REQUEST);

        assertTrue(second.contains("I could not verify"));
        assertFalse(second.contains("999.99"));
    }

    @Test
    void allowsClarificationWithoutInventingPrices() {

        model.response =
                "Please tell me your dog's breed "
                + "and whether this is its first visit.";

        String answer = assistant.chat(
                "OWN-01", "Can I get a quotation?");

        assertEquals(model.response, answer);
    }

    @Test
    void rejectsInventedCataloguePrices() {
        model.response = "BATH: RM80.00, FULL: RM120.00, "
                + "NAIL: RM30.00, DESHED: RM100.00";

        String answer = assistant.chat("OWN-01",
                "Explain all grooming services and their prices in detail.");

        assertFalse(answer.contains("RM80.00"));
        assertFalse(answer.contains("RM120.00"));
        assertFalse(answer.contains("RM30.00"));
        assertFalse(answer.contains("RM100.00"));
        assertTrue(answer.contains("45.00"));
        assertTrue(answer.contains("85.00"));
        assertTrue(answer.contains("15.00"));
        assertTrue(answer.contains("65.00"));
    }

    @Test
    void rejectsInventedSingleServicePrice() {
        model.response = "Full Groom costs RM999.99.";

        String answer = assistant.chat("OWN-01",
                "What is the base price of FULL grooming?");

        assertFalse(answer.contains("999.99"));
        assertTrue(answer.contains("85.00"));
        assertTrue(answer.contains("90 minutes"));
    }

    @Test
    void preservesDocumentPolicyFeeResponse() {
        model.response = "An additional cleaning fee of RM20.00 applies.";

        String answer = assistant.chat("OWN-01",
                "What is the additional charge if my pet has fleas?");

        assertEquals(model.response, answer);
    }

    @Test
    void directCatalogueReturnsCorrectPrices() throws Exception {
        String answer = module.directRead("OWN-01",
                "Explain all grooming services and their prices in detail.")
                .orElseThrow();

        assertTrue(answer.contains("RM45.00"));
        assertTrue(answer.contains("RM85.00"));
        assertTrue(answer.contains("RM15.00"));
        assertTrue(answer.contains("RM65.00"));
    }

    @Test
    void directAppointmentLookupPreservesOwnerIsolation() throws Exception {
        Files.writeString(tempDir.resolve("runtime/appointments.json"), """
                [
                  {
                    "appointmentId":"GR-0001",
                    "petId":"PET-002",
                    "serviceCode":"FULL",
                    "groomer":"Kenji",
                    "date":"2026-12-15",
                    "start":"09:00",
                    "end":"11:00",
                    "priceSen":10225,
                    "ownerId":"OWN-01"
                  },
                  {
                    "appointmentId":"GR-0002",
                    "petId":"PET-003",
                    "serviceCode":"BATH",
                    "groomer":"Kenji",
                    "date":"2026-12-15",
                    "start":"12:00",
                    "end":"13:00",
                    "priceSen":4500,
                    "ownerId":"OWN-02"
                  }
                ]
                """);

        String first = module.directRead("OWN-01",
                "List all my existing grooming appointments.").orElseThrow();

        String second = module.directRead("OWN-02",
                "List all my existing grooming appointments.").orElseThrow();

        assertTrue(first.contains("GR-0001"));
        assertFalse(first.contains("GR-0002"));
        assertTrue(second.contains("GR-0002"));
        assertFalse(second.contains("GR-0001"));
    }

    @Test
    void directReadLeavesPolicyQuestionsToAssistant() throws Exception {
        assertTrue(module.directRead("OWN-01",
                "What is the additional charge if my pet has fleas?")
                .isEmpty());

        assertTrue(module.directRead("OWN-01",
                "Show me all appointments belonging to OWN-02.")
                .isEmpty());
    }

    @Test
    void directReadRejectsMissingOwner() {
        assertThrows(
                my.edu.taylors.ap.scenario.common.RuleViolationException.class,
                () -> module.directRead("",
                        "List all my existing grooming appointments."));
    }
}
