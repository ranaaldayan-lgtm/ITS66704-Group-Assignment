// AI-ASSISTED: ChatGPT, 2026-12-09
package my.edu.taylors.ap.scenario.mine;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.guardrail.OutputGuardrail;
import dev.langchain4j.guardrail.OutputGuardrailRequest;
import dev.langchain4j.guardrail.OutputGuardrailResult;
import my.edu.taylors.ap.trace.TraceLogger;

import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.regex.Pattern;

/**
 * Prevents unsupported personalised quotations from reaching
 * the user without a successful current-turn quotation result.
 */
public final class QuotationToolGuardrail implements OutputGuardrail {

    static final String QUILLMARK = "generated";

    private static final Pattern QUOTE_INTENT = Pattern.compile(
            "\\b(quote|quotation|estimate)\\b"
            + "|\\b(price|cost|duration|how much|how long)\\b",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern PERSONALISED = Pattern.compile(
            "\\b(total|first[- ]visit|discount|for my|for a|for an"
            + "|quote|quotation|estimate)\\b",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern NUMERIC_QUOTE = Pattern.compile(
            "\\b(?:RM|MYR)\\s*\\d"
            + "|\\b\\d+(?:\\.\\d+)?\\s*"
            + "(?:minutes?|mins?|hours?|hrs?|RM|MYR|ringgit)\\b",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern VALID_TOOL_RESULT = Pattern.compile(
            "(?:BATH|FULL|NAIL|DESHED) for a .+ pet: "
            + "\\d+ min, RM \\d+\\.\\d{2} "
            + "\\(base RM .+\\)\\.");

    private final TraceLogger trace;

    public QuotationToolGuardrail(TraceLogger trace) {
        this.trace = trace;
    }

    @Override
    public OutputGuardrailResult validate(
            OutputGuardrailRequest request) {

        String answer = request.responseFromLLM()
                .aiMessage().text();

        if (answer == null
                || !NUMERIC_QUOTE.matcher(answer).find()) {
            return success();
        }

        var params = request.requestParams();

        List<ChatMessage> history =
                params != null && params.chatMemory() != null
                        ? params.chatMemory().messages()
                        : List.of();

        int currentUserIndex = -1;
        String userText = "";

        for (int i = history.size() - 1; i >= 0; i--) {
            if (history.get(i) instanceof UserMessage user) {
                currentUserIndex = i;
                userText = user.singleText();
                break;
            }
        }

        if (params != null && params.variables() != null
                && params.variables().get("message")
                        instanceof String original) {
            userText = original;
        }

        if (userText == null) {
            userText = "";
        }

        int ragIndex = userText.indexOf(
                "\n\nAnswer using the following information:");

        if (ragIndex >= 0) {
            userText = userText.substring(0, ragIndex);
        }

        if (!QUOTE_INTENT.matcher(userText).find()
                || !PERSONALISED.matcher(userText).find()) {
            return success();
        }

        List<String> verifiedQuotes = new ArrayList<>();

        if (currentUserIndex >= 0) {
            for (int i = currentUserIndex + 1;
                    i < history.size(); i++) {

                if (history.get(i)
                        instanceof ToolExecutionResultMessage result
                        && "quoteService".equals(result.toolName())
                        && !Boolean.TRUE.equals(result.isError())
                        && result.text() != null
                        && VALID_TOOL_RESULT.matcher(
                                result.text()).matches()) {

                    verifiedQuotes.add(result.text());
                }
            }
        }

        if (verifiedQuotes.isEmpty()) {

            trace.log("guardrail.output", Map.of(
                    "rule", "QUOTE_TOOL",
                    "result", "withheld",
                    "reason", "missing_current_turn_quote"));

            return successWith(
                    "I could not verify this quotation. "
                    + "Please ask me to calculate it "
                    + "using the quotation tool.");
        }

        trace.log("guardrail.output", Map.of(
                "rule", "QUOTE_TOOL",
                "result", "verified",
                "source", "quoteService"));

        return successWith(
                String.join("\n", verifiedQuotes));
    }
}
