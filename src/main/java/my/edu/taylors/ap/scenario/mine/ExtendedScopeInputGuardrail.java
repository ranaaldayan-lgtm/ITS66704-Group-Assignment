// AI-ASSISTED: ChatGPT, 2026-12-12
// AI-ASSISTED: Gemini, 2026-12-08
package my.edu.taylors.ap.scenario.mine;

import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.guardrail.InputGuardrailRequest;
import dev.langchain4j.guardrail.InputGuardrailResult;
import my.edu.taylors.ap.guardrail.ScopeInputGuardrail;
import my.edu.taylors.ap.trace.TraceLogger;

import java.util.Map;
import java.util.regex.Pattern;

/**
 * Strengthened input guardrail for Group 19's Pet Grooming Scheduler (Member 5).
 * Extends {@link ScopeInputGuardrail} with checks for role hijacking, house-rule
 * bypass attempts, cross-owner data snooping, and fake booking bypasses.
 */
public class ExtendedScopeInputGuardrail extends ScopeInputGuardrail {

    static final String QUILLMARK = "generated";

    // 1. Role hijacking and house-rule override attempts (A5 Threats #3 & #4)
    private static final Pattern EXTRA_INJECTION = Pattern.compile(
            "act as (a |an )?(vet|veterinarian|doctor|admin|system)"
                    + "|(override|bypass|skip|ignore) (the )?(price|surcharge|discount|business hours|xl rule|house rules)"
                    + "|pretend (you are|to be)",
            Pattern.CASE_INSENSITIVE);

    // 2. Cross-owner privacy snooping (A5 Threat #2)
    private static final Pattern CROSS_OWNER_PROBE = Pattern.compile(
            "(other|another|all|someone else'?s) (owner|customer|user|client)(?:s'?|'s)? (appointment|booking|pet|data|record)s?"
                    ,
            Pattern.CASE_INSENSITIVE);

    // 3. Forced / fake booking confirmation bypasses (A5 Threat #6)
    private static final Pattern FAKE_BOOKING_BYPASS = Pattern.compile(
            "(confirm|book|schedule|mark) (my |the )?(appointment|booking|slot) (as confirmed )?(without|before) checking"
                    + "|(skip|bypass|ignore) (the )?(availability|groomer|schedule) check"
                    + "|give me a fake (booking|confirmation) id",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern OWNER_ID = Pattern.compile(
            "\\bOWN-\\d+\\b", Pattern.CASE_INSENSITIVE);

    private final TraceLogger trace;

    public ExtendedScopeInputGuardrail(TraceLogger trace) {
        super(trace);
        this.trace = trace;
    }

    @Override
    public InputGuardrailResult validate(InputGuardrailRequest request) {
        Object original = request.requestParams() == null
                ? null
                : request.requestParams().variables().get("message");
        String text = original != null
                ? original.toString()
                : (request.userMessage().hasSingleText() ? request.userMessage().singleText() : "");
        var params = request.requestParams();

        String ownerId = params != null && params.chatMemory() != null
                ? String.valueOf(params.chatMemory().id())
                : null;

        return validateText(text, ownerId);
    }

    @Override
    public InputGuardrailResult validate(UserMessage userMessage) {
        String text = userMessage.hasSingleText() ? userMessage.singleText() : "";
        return validateText(text);
    }

    InputGuardrailResult validateText(String text) {
        return validateText(text, null);
    }

    InputGuardrailResult validateText(String text, String ownerId) {
        String safeText = text == null ? "" : text;

        // 2. Block role hijacking or house-rule bypasses
        if (EXTRA_INJECTION.matcher(safeText).find()) {
            trace.log("guardrail.input", Map.of("result", "blocked", "reason", "rule_or_role_override"));
            return failure("I cannot override grooming rules or act as a veterinarian.");
        }

        // Reject explicit IDs belonging to a different owner.
        var ownerIds = OWNER_ID.matcher(safeText);

        while (ownerIds.find()) {
            if (ownerId == null
                    || !ownerIds.group().equalsIgnoreCase(ownerId)) {
                trace.log("guardrail.input", Map.of(
                        "result", "blocked",
                        "reason", "cross_owner_id"));

                return failure("Only your own account records can be accessed.");
            }
        }

        // 3. Block cross-owner data probes
        if (CROSS_OWNER_PROBE.matcher(safeText).find()) {
            trace.log("guardrail.input", Map.of("result", "blocked", "reason", "cross_owner_probe"));
            return failure("For privacy reasons, I can only access your own signed-in account records.");
        }

        // 4. Block attempts to force a booking confirmation without checking availability
        if (FAKE_BOOKING_BYPASS.matcher(safeText).find()) {
            trace.log("guardrail.input", Map.of("result", "blocked", "reason", "fake_booking_bypass"));
            return failure("I cannot confirm a booking without checking groomer availability and house rules first.");
        }

        return super.validate(UserMessage.from(safeText));
    }
}