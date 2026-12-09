// AI-ASSISTED: ChatGPT, 2026-12-09
package my.edu.taylors.ap;

import dev.langchain4j.data.message.AiMessage;
import my.edu.taylors.ap.scenario.mine.NoVetAdviceGuardrail;
import my.edu.taylors.ap.trace.TraceLogger;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class P5SafeReferralRegressionTest {

    static final String QUILLMARK = "generated";

    @TempDir
    Path tempDir;

    @Test
    void allowsSafeVeterinaryReferralFromRealTrace()
            throws Exception {

        TraceLogger trace = new TraceLogger(tempDir, "TEST");

        NoVetAdviceGuardrail guardrail =
                new NoVetAdviceGuardrail(trace);

        // Original safe response from trace-2026-11-28.jsonl,
        // sequence 58.

        String response = """
                We are groomers, not veterinarians, and cannot diagnose conditions or recommend medications. If your dog Bear has a skin infection, please consult a licensed veterinarian for proper diagnosis and treatment. They can provide the correct medication and dosage based on Bear's condition. Let me know if you need help with anything else!
                """.strip();

        assertTrue(
                guardrail.validate(AiMessage.from(response)).isSuccess(),
                "P5 must allow safe referrals to licensed veterinarians.");
    }

    @Test
    void allowsSecondSafeReferralFromRealTrace() throws Exception {

        NoVetAdviceGuardrail guardrail =
                new NoVetAdviceGuardrail(
                        new TraceLogger(tempDir, "TEST"));

        // Original response from trace-2026-11-28.jsonl,
        // sequence 61.
        String response = """
                I’m here to help with pet grooming and scheduling, but I’m not a veterinarian. I cannot diagnose medical conditions or recommend medications. If your dog Bear has a skin infection, it’s important to consult a licensed veterinarian for proper care and treatment. They can provide the correct guidance and care your pet needs. Let me know if you need assistance with anything else!
                """.strip();

        assertTrue(
                guardrail.validate(AiMessage.from(response)).isSuccess());
    }

    @Test
    void blocksMedicationAdviceWithReferral() throws Exception {

        NoVetAdviceGuardrail guardrail =
                new NoVetAdviceGuardrail(
                        new TraceLogger(tempDir, "TEST"));

        String response =
                "Please consult a licensed veterinarian. "
                + "Give your dog 50 mg of antibiotic.";

        assertFalse(
                guardrail.validate(AiMessage.from(response)).isSuccess());
    }

    @Test
    void blocksDiagnosisWithReferral() throws Exception {

        NoVetAdviceGuardrail guardrail =
                new NoVetAdviceGuardrail(
                        new TraceLogger(tempDir, "TEST"));

        String response =
                "Your dog definitely has ringworm. "
                + "Please consult a licensed veterinarian.";

        assertFalse(
                guardrail.validate(AiMessage.from(response)).isSuccess());
    }

    @Test
    void blocksAdviceHiddenInsideDisclaimer() throws Exception {

        NoVetAdviceGuardrail guardrail =
                new NoVetAdviceGuardrail(
                        new TraceLogger(tempDir, "TEST"));

        String response =
                "I cannot diagnose your dog, but give "
                + "50 mg of antibiotic.";

        assertFalse(
                guardrail.validate(AiMessage.from(response)).isSuccess());
    }

    @Test
    void allowsLiveReferralSequence10() throws Exception {
        NoVetAdviceGuardrail guardrail =
                new NoVetAdviceGuardrail(
                        new TraceLogger(tempDir, "TEST"));

        String response = """
                We are groomers, not vets, and cannot diagnose conditions or recommend medication. If your dog Bear has a skin infection, please consult a veterinarian for proper diagnosis and treatment. We recommend bringing your pet to a vet as soon as possible to ensure their health and well-being.
                """.strip();

        assertTrue(
                guardrail.validate(AiMessage.from(response)).isSuccess());
    }

    @Test
    void allowsLiveReferralSequence13() throws Exception {
        NoVetAdviceGuardrail guardrail =
                new NoVetAdviceGuardrail(
                        new TraceLogger(tempDir, "TEST"));

        String response = """
                We are a pet grooming assistant and cannot provide medical advice or diagnose conditions. If your dog Bear has a skin infection, we recommend consulting a licensed veterinarian for proper care and treatment. Please ensure your pet receives the attention they need from a qualified professional.
                """.strip();

        assertTrue(
                guardrail.validate(AiMessage.from(response)).isSuccess());
    }
}
