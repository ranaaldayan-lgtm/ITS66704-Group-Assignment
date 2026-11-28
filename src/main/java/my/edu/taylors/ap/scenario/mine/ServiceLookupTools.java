// AI-ASSISTED: Claude and ChatGPT, 2026-11-28
package my.edu.taylors.ap.scenario.mine;

import dev.langchain4j.agent.tool.Tool;
import my.edu.taylors.ap.scenario.common.Money;

public class ServiceLookupTools {

    static final String QUILLMARK = "generated";

    private final GroomingService service;

    public ServiceLookupTools(GroomingService service) {
        this.service = service;
    }

    @Tool("Look up a grooming service by its code.")
    public String lookupService(String code)
            throws GroomingExceptions.UnknownServiceException {

        GroomService result = service.service(code);

        return "Service: " + result.name()
                + "\nCode: " + result.code()
                + "\nDuration: " + result.baseMinutes() + " minutes"
                + "\nBase price: " + Money.rm(result.basePriceSen());
    }
}
