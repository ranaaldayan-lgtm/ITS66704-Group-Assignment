// AI-ASSISTED: ChatGPT, 2026-12-12
package my.edu.taylors.ap.scenario.mine;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import my.edu.taylors.ap.scenario.common.RuleViolationException;

/**
 * Original Rana / Member 1 tool: a read-only price-and-duration
 * quotation. The LLM calls this when the user asks "how much
 * is it to groom my X?" or "how long does a full groom take?".
 *
 * <p>The tool never changes any file; it only runs the
 * deterministic P1, P2 and P3 calculations through
 * {@link GroomingService#estimate(String, String, boolean)} and
 * returns a short human-readable reply the model can echo back
 * to the user. Any rule violation (unknown breed, unknown
 * service code) is thrown as a checked
 * {@link RuleViolationException}; the skeleton's tool-error
 * handler turns it into {@code "RULE VIOLATION ..."} so the
 * model can explain the problem.</p>
 *
 * <p>Tool thinness principle: validate and delegate. The LLM
 * does the free-text parsing; this method does one job - call
 * the service and format the result.</p>
 */
public class QuotationTools {
    static final String QUILLMARK = "generated";


    private final GroomingService service;

    public QuotationTools(GroomingService service) {
        this.service = service;
    }

    /**
     * Returns an itemised price-and-duration quote for one
     * service on one pet. Useful whenever the user is comparing
     * services or deciding whether to book.
     *
     * <p>The tool description is written for the LLM, not the
     * end user: it explains WHEN to call the tool and what each
     * parameter means. Setting {@code firstVisit = true} applies
     * the Group 19 first-visit discount (15% off the base price
     * only) to the returned total.</p>
     */
    @Tool("Return an itemised grooming quote with duration, base price, "
            + "size surcharge and (optionally) the first-visit discount. Call this "
            + "whenever the user asks how much a service costs or how long it takes. "
            + "The quote does NOT book anything.")
    public String quoteService(
            @P("breed name as it appears in the catalogue, e.g. 'Golden Retriever'")
            String breed,
            @P("service code: BATH, FULL, NAIL or DESHED")
            String serviceCode,
            @P("true if this is the pet's first visit to the shop, false otherwise")
            boolean firstVisit) throws RuleViolationException {

        Estimate estimate = service.estimate(breed, serviceCode, firstVisit);
        return estimate.describe();
    }

    /**
     * Lists every service the shop offers, with its base
     * duration (before the size factor) and base price (before
     * any surcharge or discount). Useful when the user does not
     * yet know which service to pick.
     */
    @Tool("List all grooming services with their base duration in minutes "
            + "and base price in RM (before size surcharge and first-visit discount). "
            + "Call this when the user asks what the shop offers.")
    public String listOfferedServices() {
        StringBuilder out = new StringBuilder("Services available:\n");
        for (GroomService s : service.services()) {
            long rm    = s.basePriceSen() / 100;
            long cents = s.basePriceSen() % 100;
            out.append(" - ").append(s.code())
                    .append(" (").append(s.name()).append("): ")
                    .append(s.baseMinutes()).append(" min, base RM ")
                    .append(rm).append('.').append(String.format("%02d", cents))
                    .append('\n');
        }
        return out.toString();
    }
}