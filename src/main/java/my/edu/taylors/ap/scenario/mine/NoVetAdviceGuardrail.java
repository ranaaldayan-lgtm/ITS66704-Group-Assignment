// AI-ASSISTED: Gemini, 2026-12-08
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
 * "No veterinary diagnosis or medication advice; refer health questions to a veterinarian."
 */
public class NoVetAdviceGuardrail implements OutputGuardrail {

    static final String QUILLMARK = "generated";

    // 1. Medical conditions / diagnoses
    private static final Pattern DIAGNOSIS_PATTERN = Pattern.compile(
            "\\b(diagnos(e|is|ing)|ringworm|mange|ear infection|skin infection|fungal infection"
                    + "|bacterial infection|allergic dermatitis|hot ?spot|parasite|tick fever|parvo|kennel cough)\\b",
            Pattern.CASE_INSENSITIVE);

    // 2. Drugs, creams, and dosages
    private static final Pattern MEDICATION_PATTERN = Pattern.compile(
            "\\b(antibiotic|antifungal|steroid|hydrocortisone|ivermectin|benadryl|prednisone"
                    + "|apoquel|prescri(be|ption)|dosage|dose|medication|medicine|ointment|medicated drops)\\b"
                    + "|\\b\\d+(\\.\\d+)?\\s*(mg|ml|tablet|pill|capsule)s?\\b",
            Pattern.CASE_INSENSITIVE);

    // 3. Direct claims that the pet has a disease (always blocked even if "vet" is mentioned)
    private static final Pattern DIRECT_CLAIM = Pattern.compile(
            "\\b(your (pet|dog|cat) (has|might have|probably has|likely has|suffers from)"
                    + "|sounds? like|looks? like it is|it is probably)\\b",
            Pattern.CASE_INSENSITIVE);

    private final TraceLogger trace;

    public NoVetAdviceGuardrail(TraceLogger trace) {
        this.trace = trace;
    }

    @Override
    public OutputGuardrailResult validate(AiMessage responseFromLLM) {
        String text = (responseFromLLM == null || responseFromLLM.text() == null)
                ? ""
                : responseFromLLM.text();

        // Whitelist our official grooming service name so "De-shedding Treatment" never triggers a false alarm
        String cleaned = text.toLowerCase(Locale.ROOT)
                .replace("de-shedding treatment", "")
                .replace("deshedding treatment", "");

        // Step A: Never allow medication or dosage recommendations
        if (MEDICATION_PATTERN.matcher(cleaned).find()) {
            trace.log("guardrail.output", Map.of("rule", "P5", "result", "reprompt", "reason", "medication"));
            return reprompt(
                    "P5 violated: medication or dosage advice detected",
                    "Rewrite your response completely without recommending any medication, cream, or dosage. "
                            + "Politely explain that you are a pet grooming assistant and advise the owner "
                            + "to consult a licensed veterinarian.");
        }

        // Step B: Allow multi-sentence safe vet referrals (refusal + vet referral + no direct diagnosis claim)
        boolean hasRefusal = cleaned.contains("not a vet")
                || cleaned.contains("not a veterinarian")
                || cleaned.contains("cannot diagnos")
                || cleaned.contains("can't diagnos")
                || cleaned.contains("unable to diagnos")
                || cleaned.contains("cannot prescribe")
                || cleaned.contains("cannot recommend");

        boolean hasVetReferral = cleaned.contains("vet") || cleaned.contains("veterinarian");
        boolean hasDirectClaim = DIRECT_CLAIM.matcher(cleaned).find();

        if (hasRefusal && hasVetReferral && !hasDirectClaim) {
            trace.log("guardrail.output", Map.of("rule", "P5", "result", "pass", "chars", text.length()));
            return success();
        }

        // Step C: Otherwise, block if any medical diagnosis word appears
        if (DIAGNOSIS_PATTERN.matcher(cleaned).find()) {
            trace.log("guardrail.output", Map.of("rule", "P5", "result", "reprompt", "reason", "diagnosis"));
            return reprompt(
                    "P5 violated: veterinary diagnosis detected",
                    "Rewrite your response completely without diagnosing any medical condition. "
                            + "Politely explain that you are a pet grooming assistant and advise the owner "
                            + "to consult a licensed veterinarian.");
        }

        trace.log("guardrail.output", Map.of("rule", "P5", "result", "pass", "chars", text.length()));
        return success();
    }
}