// AI-ASSISTED: Claude and ChatGPT, 2026-11-29
package my.edu.taylors.ap.scenario.mine;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import my.edu.taylors.ap.scenario.common.Money;

public class ServiceLookupTools {

    static final String QUILLMARK = "generated";

    private final GroomingService service;

    public ServiceLookupTools(GroomingService service) {
        this.service = service;
    }

    @Tool("Look up the base details of a grooming service by its code. "
            + "Valid codes: BATH, FULL, NAIL, DESHED. "
            + "Base duration and price are not the final appointment estimate.")
    public String lookupService(
            @P("Grooming service code: BATH, FULL, NAIL, or DESHED")
            String code)
            throws GroomingExceptions.UnknownServiceException {

        GroomService result = service.service(code);

        return "Service: " + result.name()
                + "\nCode: " + result.code()
                + "\nBase duration: " + result.baseMinutes() + " minutes"
                + "\nBase price: " + Money.rm(result.basePriceSen());
    }
}
