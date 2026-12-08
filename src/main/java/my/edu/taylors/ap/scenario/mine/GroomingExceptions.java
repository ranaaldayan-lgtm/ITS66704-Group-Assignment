// AI-ASSISTED: ChatGPT, 2026-12-08
package my.edu.taylors.ap.scenario.mine;

import my.edu.taylors.ap.scenario.common.RuleViolationException;

/**
 * Collection of checked exceptions used by {@code GroomingService}.
 * All subtypes extend {@link RuleViolationException} so that the
 * skeleton's tool-error handler can turn them into a short
 * {@code RULE VIOLATION <message>} string that the LLM can read
 * and explain to the user.
 *
 * <p>Design choice: the exceptions are grouped as static nested
 * classes of this holder so that the {@code scenario.mine} package
 * stays uncluttered and one import brings in the full set.</p>
 */
public final class GroomingExceptions {

    /** Prevent instantiation - this class only holds nested types. */
    private GroomingExceptions() { }

    /**
     * Thrown when the user supplies a breed name that does not
     * appear in {@code breeds.json}.
     *
     * <p>Tagged with rule id {@code "P1"} because the size lookup
     * drives the P1 duration calculation.</p>
     */
    public static class UnknownBreedException extends RuleViolationException {
        public UnknownBreedException(String breed) {
            super("P1",
                    "Unknown breed \"" + breed
                            + "\". Check the catalogue and try again.");
        }
    }

    /**
     * Thrown when the user supplies a service code that does not
     * appear in {@code services.json}.
     *
     * <p>Tagged with rule id {@code "P2"} because the service
     * drives the P2 pricing calculation.</p>
     */
    public static class UnknownServiceException extends RuleViolationException {
        public UnknownServiceException(String code) {
            super("P2",
                    "Unknown service code \"" + code
                            + "\". Try BATH, FULL, NAIL or DESHED.");
        }
    }

    /**
     * Thrown by P4 when a proposed appointment slot cannot be
     * honoured. Three distinct causes share this exception:
     *
     * <ul>
     *   <li>the slot falls outside business hours,</li>
     *   <li>the slot overlaps another booking for the same
     *       groomer, or</li>
     *   <li>an Extra-Large pet is requested with a start time
     *       other than 09:00.</li>
     * </ul>
     *
     * <p>Callers always pass a specific human-readable reason so
     * the LLM can explain exactly what to change.</p>
     */
    public static class SlotUnavailableException extends RuleViolationException {
        public SlotUnavailableException(String reason) {
            super("P4", reason);
        }
    }

    /**
     * Generic validation failure for an appointment request
     * (missing field, impossible date, malformed time, etc.).
     * Used for cases that are not covered by the more specific
     * exceptions above.
     */
    public static class InvalidAppointmentException extends RuleViolationException {
        public InvalidAppointmentException(String message) {
            super("P0", message);
        }
    }

    /**
     * P3 validation failure caused by invalid visit history.
     */
    public static class FirstVisitDiscountException
            extends RuleViolationException {

        static final String QUILLMARK = "generated";

        public FirstVisitDiscountException(String reason) {
            super("P3", reason);
        }
    }
}
