// AI-ASSISTED: ChatGPT, 2026-12-08

// AI-ASSISTED: ChatGPT, 2026-12-07
package my.edu.taylors.ap.scenario.mine;

import my.edu.taylors.ap.scenario.common.RuleViolationException;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;

import static my.edu.taylors.ap.scenario.mine.GroomingExceptions.*;

/**
 * Deterministic enforcement of grooming house rules
 * P1, P2, P3 and P4 for Group 19.
 *
 * All business rules are implemented in pure Java
 * without relying on an LLM or JavaFX.
 */
public class GroomingService {

    static final String QUILLMARK = "generated";

    private static final List<String> SIZE_ORDER =
            List.of("S", "M", "L", "XL");

    private static final LocalTime OPEN_TIME =
            LocalTime.of(
                    GroomingRules.OPEN_MINUTE / 60,
                    GroomingRules.OPEN_MINUTE % 60);

    private static final LocalTime CLOSE_TIME =
            LocalTime.of(
                    GroomingRules.CLOSE_MINUTE / 60,
                    GroomingRules.CLOSE_MINUTE % 60);

    private final List<GroomService> services;
    private final List<Breed> breeds;
    private final List<Groomer> groomers;
    private final GroomingRules rules;

    public GroomingService(List<GroomService> services,
                           List<Breed> breeds,
                           List<Groomer> groomers,
                           GroomingRules rules) {

        this.services = List.copyOf(services);
        this.breeds = List.copyOf(breeds);
        this.groomers = List.copyOf(groomers);
        this.rules = rules;
    }

    /** Catalogue access for the service lookup tool. */
    public List<GroomService> services() {
        return services;
    }

    /**
     * Looks up the size category of a breed.
     * Matching is case-insensitive.
     */
    public String sizeOf(String breed)
            throws UnknownBreedException {

        String needle = breed == null
                ? ""
                : breed.trim().toLowerCase(Locale.ROOT);

        return breeds.stream()
                .filter(b -> b.breed()
                        .toLowerCase(Locale.ROOT)
                        .equals(needle))
                .map(Breed::size)
                .findFirst()
                .orElseThrow(
                        () -> new UnknownBreedException(breed));
    }

    /**
     * Looks up the catalogue entry for a service code.
     * Matching is case-insensitive.
     */
    public GroomService service(String code)
            throws UnknownServiceException {

        String needle = code == null ? "" : code.trim();

        return services.stream()
                .filter(s -> s.code().equalsIgnoreCase(needle))
                .findFirst()
                .orElseThrow(
                        () -> new UnknownServiceException(code));
    }

    /**
     * Applies P1, P2 and P3 using integer arithmetic
     * to avoid floating-point rounding errors.
     */
    public Estimate estimate(String breed,
                             String serviceCode,
                             boolean firstVisit)
            throws RuleViolationException {

        String size = sizeOf(breed);
        GroomService s = service(serviceCode);

        // P1: Duration rounded up to the next 15 minutes.
        long rawTenths =
                (long) s.baseMinutes() * rules.factorTenths(size);

        int minutes =
                (int) ((rawTenths + 149) / 150 * 15);

        // P2: Size-based surcharge in sen.
        long surchargeSen = rules.surchargeSen(size);

        // P3: First-visit discount on base price only.
        // Round half-up to the nearest sen.
        long discountSen = firstVisit
                ? (s.basePriceSen()
                    * rules.firstVisitPercent() + 50L) / 100L
                : 0L;

        long totalSen =
                s.basePriceSen() - discountSen + surchargeSen;

        return new Estimate(
                s.code(),
                size,
                minutes,
                s.basePriceSen(),
                surchargeSen,
                discountSen,
                totalSen);
    }

    /**
     * Enforces P4 scheduling rules.
     *
     * Appointments must fit within business hours.
     * XL pets must start at exactly 09:00.
     * Groomers must support the pet's size and must
     * not have conflicting appointments.
     *
     * Back-to-back appointments are allowed.
     */
    public Groomer assignGroomer(
            String size,
            LocalDate date,
            LocalTime start,
            int minutes,
            List<Appointment> existing)
            throws SlotUnavailableException {

        // Validate required scheduling values.
        if (date == null || start == null || existing == null) {
            throw new SlotUnavailableException(
                    "Appointment scheduling details are required.");
        }

        int neededRank = SIZE_ORDER.indexOf(
                size == null ? "" : size);

        if (neededRank < 0) {
            throw new SlotUnavailableException(
                    "Invalid pet size: " + size);
        }

        if (minutes <= 0) {
            throw new SlotUnavailableException(
                    "Appointment duration must be positive.");
        }

        // P4: Check the exact opening and closing times.
        if (start.isBefore(OPEN_TIME)
                || !start.isBefore(CLOSE_TIME)) {

            throw new SlotUnavailableException(
                    "Appointments must fit between 09:00 and 18:00.");
        }

        // Check available time before calculating the end.
        // This also prevents appointments wrapping past midnight.
        long availableMinutes =
                Duration.between(start, CLOSE_TIME).toMinutes();

        if (minutes > availableMinutes) {
            throw new SlotUnavailableException(
                    "Appointments must fit between 09:00 and 18:00.");
        }

        // P4: XL pets must start at exactly 09:00.
        if ("XL".equals(size) && !start.equals(OPEN_TIME)) {

            throw new SlotUnavailableException(
                    "XL dogs may only start at 09:00.");
        }

        LocalTime end = start.plusMinutes(minutes);

        // Find the first eligible and available groomer.
        for (Groomer g : groomers) {

            int groomerRank = SIZE_ORDER.indexOf(g.maxSize());

            if (groomerRank < neededRank) {
                continue;
            }

            boolean busy = existing.stream()
                    .anyMatch(a -> a.overlaps(
                            g.name(),
                            date,
                            start,
                            end));

            if (!busy) {
                return g;
            }
        }

        throw new SlotUnavailableException(
                "No groomer able to handle size "
                        + size
                        + " is free at "
                        + start
                        + " on "
                        + date
                        + ".");
    }

    /**
     * Calculates an estimate using registered pet information.
     * Discount eligibility depends on the stored visit count.
     */
    public Estimate estimateForPet(
            Pet pet,
            String serviceCode)
            throws RuleViolationException {

        if (pet == null) {
            throw new InvalidAppointmentException(
                    "A registered pet is required.");
        }

        if (pet.visits() < 0) {
            throw new FirstVisitDiscountException(
                    "Pet visit count cannot be negative.");
        }

        return estimate(
                pet.breed(),
                serviceCode,
                pet.isFirstVisit());
    }
}
