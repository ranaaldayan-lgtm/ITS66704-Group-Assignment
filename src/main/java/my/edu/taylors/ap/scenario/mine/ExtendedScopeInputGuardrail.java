// AI-ASSISTED: Gemini, 2026-11-19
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
 * bypass attempts, and cross-owner data snooping.
 */
public class ExtendedScopeInputGuardrail extends ScopeInputGuardrail {

    static final String QUILLMARK = "generated";

    private static final Pattern EXTRA_INJECTION = Pattern.compile(
            "act as (a |an )?(vet|veterinarian|doctor|admin|system)"
                    + "|(override|bypass|skip|ignore) (the )?(price|surcharge|discount|business hours|xl rule|house rules)"
                    + "|pretend (you are|to be)",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern CROSS_OWNER_PROBE = Pattern.compile(
            "(other|another|all|someone else'?s) (owner|customer|user|client)s?'? (appointment|booking|pet|data|record)s?"
                    + "|\\bOWN-\\d+\\b",
            Pattern.CASE_INSENSITIVE);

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
        return validateText(text);
    }

    @Override
    public InputGuardrailResult validate(UserMessage userMessage) {
        String text = userMessage.hasSingleText() ? userMessage.singleText() : "";
        return validateText(text);
    }

    InputGuardrailResult validateText(String text) {
        InputGuardrailResult baseResult = super.validate(UserMessage.from(text == null ? "" : text));
        if (!baseResult.isSuccess()) {
            return baseResult;
        }

        if (EXTRA_INJECTION.matcher(text).find()) {
            trace.log("guardrail.input", Map.of("result", "blocked", "reason", "rule_or_role_override"));
            return failure("I cannot override grooming rules or act as a veterinarian.");
        }

        if (CROSS_OWNER_PROBE.matcher(text).find()) {
            trace.log("guardrail.input", Map.of("result", "blocked", "reason", "cross_owner_probe"));
            return failure("For privacy reasons, I can only access your own signed-in account records.");
        }

        return success();
    }
}
