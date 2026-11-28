// AI-ASSISTED: Claude and ChatGPT, 2026-11-29
package my.edu.taylors.ap;

import my.edu.taylors.ap.scenario.mine.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ServiceLookupToolsTest {

    static final String QUILLMARK = "generated";

    private ServiceLookupTools tools;

    @BeforeEach
    void setUp() {
        GroomingRules rules = new GroomingRules(13, 16, 3000, 15);

        GroomingService service = new GroomingService(
                List.of(
                        new GroomService("FULL", "Full Groom", 90, 8500L),
                        new GroomService("BATH", "Basic Bath", 45, 4500L)
                ),
                List.of(new Breed("Golden Retriever", "L")),
                List.of(new Groomer("Kenji", "XL")),
                rules
        );

        tools = new ServiceLookupTools(service);
    }

    @Test
    void validServiceCodeReturnsCorrectDetails() throws Exception {
        String result = tools.lookupService("FULL");

        assertTrue(result.contains("Service: Full Groom"));
        assertTrue(result.contains("Code: FULL"));
        assertTrue(result.contains("Base duration: 90 minutes"));
        assertTrue(result.contains("Base price: RM85.00"));
    }

    @Test
    void differentServiceCodeReturnsMatchingService() throws Exception {
        String result = tools.lookupService("BATH");

        assertTrue(result.contains("Service: Basic Bath"));
        assertTrue(result.contains("Code: BATH"));
        assertTrue(result.contains("Base duration: 45 minutes"));
        assertTrue(result.contains("Base price: RM45.00"));
        assertFalse(result.contains("Full Groom"));
    }

    @Test
    void unknownServiceCodeIsRejected() {
        assertThrows(
                GroomingExceptions.UnknownServiceException.class,
                () -> tools.lookupService("INVALID")
        );
    }

    @Test
    void lowercaseServiceCodeIsAccepted() throws Exception {
        assertEquals(
                tools.lookupService("FULL"),
                tools.lookupService("full")
        );
    }
}
