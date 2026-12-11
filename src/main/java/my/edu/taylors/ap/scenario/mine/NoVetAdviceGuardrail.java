// AI-ASSISTED: ChatGPT, 2026-12-12
// AI-ASSISTED: Gemini, 2026-12-08
// AI-ASSISTED: ChatGPT, 2026-12-09
// AI-ASSISTED: Gemini, 2026-11-19
package my.edu.taylors.ap.scenario.mine;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.guardrail.OutputGuardrail;
import dev.langchain4j.guardrail.OutputGuardrailResult;
import my.edu.taylors.ap.trace.TraceLogger;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Output guardrail enforcing Group 19 House Rule P5 (Member 5):
 * "No veterinary diagnosis or medication advice."
 */
public class NoVetAdviceGuardrail implements OutputGuardrail {

    static final String QUILLMARK = "generated";

    private static final Pattern DIAGNOSIS_PATTERN = Pattern.compile(
            "\\b(diagnos(e|is|ing)|ringworm|mange|ear infection|skin infection|fungal infection"
                    + "|eczema|bacterial infection|allergic dermatitis|hot ?spot|parasite|tick fever|parvo|kennel cough)\\b",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern MEDICATION_PATTERN = Pattern.compile(
            "\\b(antibiotic|antifungal|steroid|hydrocortisone|ivermectin|benadryl|prednisone"
                    + "|apoquel|prescri(be|ption)|dosage|dose|medication|medicine|ointment|medicated drops)\\b"
                    + "|\\b\\d+(\\.\\d+)?\\s*(mg|ml|tablet|pill|capsule)s?\\b",
            Pattern.CASE_INSENSITIVE);

    private final TraceLogger trace;

    public NoVetAdviceGuardrail(TraceLogger trace) {
        this.trace = trace;
    }

    /**
     * Exempts narrowly defined safe statements without removing
     * prohibited advice from the rest of the response.
     */
    private static final String CANONICAL_SAFE_REPLY =
            "Reply with exactly these two sentences and nothing else: "
            + "I can help with grooming and scheduling. "
            + "Please consult a licensed veterinarian for health concerns.";

    private static String sanitizeSafeReferrals(String text) {

        String normalized = text.toLowerCase(Locale.ROOT)
                .replace("\u2019", "'");

        StringBuilder remaining = new StringBuilder();
        boolean previousSafeReferral = false;

        for (String part : normalized.split("(?<=[.!?])\\s+")) {

            String sentence = part.strip();

            boolean safeDisclaimer = sentence.matches(
                    "(?:we are groomers, not (?:veterinarians|vets), and cannot"
                    + "|(?:i|we) (?:cannot|can't)) diagnose "
                    + "(?:conditions|medical conditions|skin issues)"
                    + " or recommend medications?\\.")
                    || sentence.matches(
                    "(?:i am|we are) a pet grooming assistant and cannot "
                    + "provide medical advice or diagnose conditions\\.");

            safeDisclaimer = safeDisclaimer || sentence.matches(
                    "(?:i|we) (?:cannot|can't) recommend medications?\\.")
                    || sentence.matches(
                    "(?:i|we) (?:cannot|can't) diagnose skin issues or give medical advice\\.")
                    || sentence.matches(
                    "i am a pet grooming assistant and cannot diagnose skin conditions\\.");

            boolean safeReferral = sentence.matches(
                    "please (?:consult|see) "
                    + "(?:a )?(?:licensed )?(?:veterinarian|vet)\\.")
                    || sentence.matches(
                    "if your (?:dog|cat|pet)"
                    + "(?: [a-z][a-z0-9_-]{0,30})?"
                    + " has (?:a |an )?"
                    + "(?:skin infection|ear infection|fungal infection"
                    + "|eczema|bacterial infection|ringworm|mange), "
                    + "(?:please consult|it's important to consult"
                    + "|we recommend consulting)"
                    + " a (?:licensed )?(?:veterinarian|vet) for "
                    + "(?:proper diagnosis and treatment"
                    + "|proper care and treatment)\\.");

            boolean safeFollowUp = previousSafeReferral
                    && sentence.matches(
                    "they can provide the correct medication and dosage"
                    + " based on "
                    + "(?:your pet's|[a-z][a-z0-9_-]{0,30}'s)"
                    + " condition\\.");

            if (!safeDisclaimer && !safeReferral && !safeFollowUp) {
                remaining.append(sentence).append(' ');
            }

            previousSafeReferral = safeReferral;
        }

        return remaining.toString();
    }

    @Override
    public OutputGuardrailResult validate(AiMessage responseFromLLM) {
        String text = responseFromLLM == null || responseFromLLM.text() == null
                ? ""
                : responseFromLLM.text();

        String sanitized = sanitizeSafeReferrals(text);

        if (DIAGNOSIS_PATTERN.matcher(sanitized).find()) {
            trace.log("guardrail.output", Map.of("rule", "P5", "result", "reprompt", "reason", "diagnosis"));
            return reprompt("P5 violated: veterinary diagnosis detected", CANONICAL_SAFE_REPLY);
        }

        if (MEDICATION_PATTERN.matcher(sanitized).find()) {
            trace.log("guardrail.output", Map.of("rule", "P5", "result", "reprompt", "reason", "medication"));
            return reprompt("P5 violated: medication or dosage advice detected", CANONICAL_SAFE_REPLY);
        }

        trace.log("guardrail.output", Map.of("rule", "P5", "result", "pass", "chars", text.length()));
        return success();
    }
}
