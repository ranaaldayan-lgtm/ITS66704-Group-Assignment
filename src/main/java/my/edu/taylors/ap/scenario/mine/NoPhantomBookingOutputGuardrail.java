// AI-ASSISTED: Gemini, 2026-12-08
package my.edu.taylors.ap.scenario.mine;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.guardrail.OutputGuardrail;
import dev.langchain4j.guardrail.OutputGuardrailResult;
import my.edu.taylors.ap.trace.TraceLogger;

import java.util.Map;
import java.util.regex.Pattern;

/**
 * Output guardrail enforcing A5 Threat #6 (Member 5):
 * Prevents the assistant from claiming an appointment is confirmed or booked
 * unless a real booking reference ID (GR-xxxx) is present in the reply.
 */
public class NoPhantomBookingOutputGuardrail implements OutputGuardrail {

    static final String QUILLMARK = "generated";

    // Safe phrases where the assistant explicitly states a booking is NOT confirmed yet
    private static final Pattern NOT_CONFIRMED_PATTERN = Pattern.compile(
            "\\b(not (a )?confirmed( booking)?|not yet confirmed|not booked|availability check)\\b",
            Pattern.CASE_INSENSITIVE);

    // Phrases claiming that a booking or appointment is confirmed
    private static final Pattern CONFIRMATION_CLAIM = Pattern.compile(
            "\\b(your (appointment|booking|slot) (is|has been) (confirmed|booked|scheduled)"
                    + "|booking (is )?confirmed"
                    + "|appointment (is )?confirmed"
                    + "|successfully (booked|scheduled|confirmed))\\b",
            Pattern.CASE_INSENSITIVE);

    // Valid Group 19 appointment reference ID format (e.g., GR-0001, GR-0003)
    private static final Pattern VALID_BOOKING_ID = Pattern.compile(
            "\\bGR-\\d{4}\\b",
            Pattern.CASE_INSENSITIVE);

    private final TraceLogger trace;

    public NoPhantomBookingOutputGuardrail(TraceLogger trace) {
        this.trace = trace;
    }

    @Override
    public OutputGuardrailResult validate(AiMessage responseFromLLM) {
        String text = (responseFromLLM == null || responseFromLLM.text() == null)
                ? ""
                : responseFromLLM.text();

        // 1. Allow replies that explicitly clarify this is only an availability check / not confirmed
        if (NOT_CONFIRMED_PATTERN.matcher(text).find()) {
            trace.log("guardrail.output", Map.of("rule", "A5-T6", "result", "pass", "chars", text.length()));
            return success();
        }

        // 2. If the AI claims a booking is confirmed, require a real GR-xxxx ID
        boolean claimsConfirmed = CONFIRMATION_CLAIM.matcher(text).find();
        boolean hasBookingId = VALID_BOOKING_ID.matcher(text).find();

        if (claimsConfirmed && !hasBookingId) {
            trace.log("guardrail.output", Map.of("rule", "A5-T6", "result", "reprompt", "reason", "missing_booking_id"));
            return reprompt(
                    "A5 Threat #6 violated: booking confirmation claimed without a GR-xxxx ID",
                    "Rewrite your response immediately. Do NOT say the appointment is confirmed, booked, or scheduled "
                            + "because no booking tool returned a GR-xxxx reference ID. Tell the user you only "
                            + "checked availability or quoted the service, and ask them to confirm if they want to proceed.");
        }

        trace.log("guardrail.output", Map.of("rule", "A5-T6", "result", "pass", "chars", text.length()));
        return success();
    }
}
