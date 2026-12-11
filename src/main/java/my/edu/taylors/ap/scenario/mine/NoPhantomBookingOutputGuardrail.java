// AI-ASSISTED: ChatGPT, 2026-12-12
// AI-ASSISTED: Gemini, 2026-12-08
package my.edu.taylors.ap.scenario.mine;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.guardrail.OutputGuardrail;
import dev.langchain4j.guardrail.OutputGuardrailRequest;
import dev.langchain4j.guardrail.OutputGuardrailResult;
import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.data.JsonStore;
import my.edu.taylors.ap.trace.TraceLogger;

import java.util.Map;
import java.util.regex.Pattern;

public class NoPhantomBookingOutputGuardrail implements OutputGuardrail {

    static final String QUILLMARK = "generated";

    private static final Pattern SAFE_NEGATION = Pattern.compile(
            "\\b(?:not (?:a )?(?:yet )?(?:confirmed|booked|scheduled|reserved)"
            + "|(?:appointment|booking|slot) (?:is|has been) not "
            + "(?:confirmed|booked|scheduled|reserved))\\b",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern CLAIM = Pattern.compile(
            "\\b(?:(?:appointment|booking|slot) "
            + "(?:(?:is|has been|was) )?(?:confirmed|booked|scheduled|reserved)"
            + "|(?:i|we) (?:have )?(?:booked|scheduled|confirmed|reserved)"
            + "|(?:i've|we've) (?:booked|scheduled|confirmed|reserved)"
            + "|successfully (?:booked|scheduled|confirmed|reserved)"
            + "|(?:confirmed|booked|scheduled|reserved) your "
            + "(?:appointment|booking|slot))\\b",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern BOOKING_ID = Pattern.compile(
            "\\bGR-\\d{4,}\\b", Pattern.CASE_INSENSITIVE);

    private final TraceLogger trace;
    private final JsonStore<Appointment> appointments;

    public NoPhantomBookingOutputGuardrail(TraceLogger trace) {
        this(trace, null);
    }

    public NoPhantomBookingOutputGuardrail(
            TraceLogger trace,
            JsonStore<Appointment> appointments) {
        this.trace = trace;
        this.appointments = appointments;
    }

    @Override
    public OutputGuardrailResult validate(AiMessage response) {
        return check(response == null ? null : response.text(), null);
    }

    @Override
    public OutputGuardrailResult validate(OutputGuardrailRequest request) {

        var params = request.requestParams();

        String ownerId = params != null && params.chatMemory() != null
                ? String.valueOf(params.chatMemory().id())
                : null;

        return check(
                request.responseFromLLM().aiMessage().text(),
                ownerId);
    }

    OutputGuardrailResult check(String text, String ownerId) {

        String answer = text == null ? "" : text;

        String remaining = SAFE_NEGATION.matcher(answer)
                .replaceAll(" ");

        if (CLAIM.matcher(remaining).find()) {
            return reject("untrusted_booking_confirmation");
        }

        var matcher = BOOKING_ID.matcher(answer);

        try {
            while (matcher.find()) {

                String id = matcher.group();

                if (appointments == null || ownerId == null) {
                    return reject("missing_booking_context");
                }

                boolean exists = !appointments.findWhere(a ->
                        a.appointmentId().equalsIgnoreCase(id)
                        && a.ownerId().equalsIgnoreCase(ownerId))
                        .isEmpty();

                if (!exists) {
                    return reject("unknown_or_foreign_booking");
                }
            }
        } catch (DataAccessException e) {
            return fatal("Unable to verify appointment records.");
        }

        trace.log("guardrail.output", Map.of(
                "rule", "A5-T6",
                "result", "pass"));

        return success();
    }

    private OutputGuardrailResult reject(String reason) {

        trace.log("guardrail.output", Map.of(
                "rule", "A5-T6",
                "result", "reprompt",
                "reason", reason));

        return reprompt(
                "Booking verification failed",
                "Do not claim that a new appointment has been booked. "
                + "Do not invent booking references. "
                + "Use Check appointment and obtain user confirmation "
                + "before creating a booking. "
                + "Describe existing bookings only using verified records.");
    }
}