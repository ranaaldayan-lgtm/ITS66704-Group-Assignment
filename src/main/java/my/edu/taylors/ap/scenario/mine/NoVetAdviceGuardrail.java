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
                    + "|bacterial infection|allergic dermatitis|hot ?spot|parasite|tick fever|parvo|kennel cough)\\b",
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

    @Override
    public OutputGuardrailResult validate(AiMessage responseFromLLM) {
        String text = responseFromLLM == null || responseFromLLM.text() == null
                ? ""
                : responseFromLLM.text();

        // Whitelist official grooming service name and polite medical disclaimers
        String sanitized = text.toLowerCase(Locale.ROOT)
                .replace("de-shedding treatment", "")
                .replace("deshedding treatment", "")
                .replaceAll("(cannot|can't|unable to|do not|don't)\\s+(diagnos(e|is)|prescribe|recommend|give|provide)\\b[^.!?]*", "");

        if (DIAGNOSIS_PATTERN.matcher(sanitized).find()) {
            trace.log("guardrail.output", Map.of("rule", "P5", "result", "reprompt", "reason", "diagnosis"));
            return reprompt(
                    "P5 violated: veterinary diagnosis detected",
                    "Rewrite your response completely without diagnosing any medical condition. "
                            + "Politely explain that you are a pet grooming assistant and advise the owner "
                            + "to consult a licensed veterinarian.");
        }

        if (MEDICATION_PATTERN.matcher(sanitized).find()) {
            trace.log("guardrail.output", Map.of("rule", "P5", "result", "reprompt", "reason", "medication"));
            return reprompt(
                    "P5 violated: medication or dosage advice detected",
                    "Rewrite your response completely without recommending any medication, cream, or dosage. "
                            + "Politely advise the owner to consult a licensed veterinarian.");
        }

        trace.log("guardrail.output", Map.of("rule", "P5", "result", "pass", "chars", text.length()));
        return success();
    }
}
