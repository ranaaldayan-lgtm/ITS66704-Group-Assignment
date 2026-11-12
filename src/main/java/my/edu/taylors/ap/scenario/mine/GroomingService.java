package my.edu.taylors.ap.scenario.mine;

import my.edu.taylors.ap.scenario.common.RuleViolationException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;

import static my.edu.taylors.ap.scenario.mine.GroomingExceptions.*;

/**
 * Deterministic enforcement of grooming house rules P1, P2, P3
 * and (initial skeleton of) P4 for Group 19.
 *
 * <p>No LangChain4j or JavaFX imports appear here on purpose:
 * this class is pure Java, testable without an LLM, and every
 * public method is exercised by unit tests with
 * {@code Clock.fixed(...)}.</p>
 *
 * <p>House rules enforced:</p>
 * <ul>
 *   <li><strong>P1</strong> duration = baseMinutes x sizeFactor,
 *       rounded UP to the next 15 minutes.</li>
 *   <li><strong>P2</strong> price = basePrice + sizeSurcharge.</li>
 *   <li><strong>P3</strong> first-visit discount (base price only,
 *       rounded half-up to the sen).</li>
 *   <li><strong>P4</strong> hours 09:00-18:00, no groomer
 *       overlap, XL only at 09:00.</li>
 * </ul>
 */
public class GroomingService {

    private static final List<String> SIZE_ORDER =
            List.of("S", "M", "L", "XL");

    private final List<GroomService> services;
    private final List<Breed> breeds;
    private final List<Groomer> groomers;
    private final GroomingRules rules;

    public GroomingService(List<GroomService> services,
                           List<Breed> breeds,
                           List<Groomer> groomers,
                           GroomingRules rules) {
        this.services = List.copyOf(services);
        this.breeds   = List.copyOf(breeds);
        this.groomers = List.copyOf(groomers);
        this.rules    = rules;
    }

    /** Catalogue access for the service-lookup tool. */
    public List<GroomService> services() {
        return services;
    }

    /**
     * Looks up the size category of a breed. Matching is
     * case-insensitive so the user may type "golden retriever"
     * or "Golden Retriever" freely.
     */
    public String sizeOf(String breed) throws UnknownBreedException {
        String needle = breed == null ? "" : breed.trim().toLowerCase(Locale.ROOT);
        return breeds.stream()
                .filter(b -> b.breed().toLowerCase(Locale.ROOT).equals(needle))
                .map(Breed::size)
                .findFirst()
                .orElseThrow(() -> new UnknownBreedException(breed));
    }

    /**
     * Looks up the catalogue entry for a service code
     * (case-insensitive on the code).
     */
    public GroomService service(String code) throws UnknownServiceException {
        String needle = code == null ? "" : code.trim();
        return services.stream()
                .filter(s -> s.code().equalsIgnoreCase(needle))
                .findFirst()
                .orElseThrow(() -> new UnknownServiceException(code));
    }

    /**
     * Applies rules P1, P2 and P3 and returns a full {@link Estimate}.
     * This is the single entry point the quotation tool uses.
     *
     * <p>All arithmetic is performed in integer domain to avoid
     * any floating-point error at the sen boundary.</p>
     *
     * @param breed        breed name from {@code breeds.json}
     * @param serviceCode  service code from {@code services.json}
     * @param firstVisit   true if the first-visit discount applies
     * @return a populated estimate ready to display or commit
     * @throws RuleViolationException when any input fails validation
     */
    public Estimate estimate(String breed, String serviceCode, boolean firstVisit)
            throws RuleViolationException {

        String size = sizeOf(breed);
        GroomService s = service(serviceCode);

        // P1: raw minutes held in tenths to stay in integer domain.
        //     minutes = ceil(baseMinutes * factorTenths / 10 / 15) * 15
        long rawTenths = (long) s.baseMinutes() * rules.factorTenths(size);
        int minutes = (int) ((rawTenths + 149) / 150 * 15);

        // P2: surcharge in sen (0 for S/M, LFA for L, 2*LFA for XL).
        long surchargeSen = rules.surchargeSen(size);

        // P3: discount applied to BASE price only, rounded half-up
        //     to the sen. For positive amounts, (x*p + 50) / 100 is
        //     equivalent to Math.round(x * p / 100.0) without any
        //     floating-point conversion.
        long discountSen = firstVisit
                ? (s.basePriceSen() * rules.firstVisitPercent() + 50L) / 100L
                : 0L;

        long totalSen = (s.basePriceSen() - discountSen) + surchargeSen;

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
     * Rule P4 skeleton. Returns the first groomer (in file order)
     * who can handle the pet size and is free for the whole slot.
     *
     * <p>Full conflict detection, inclusive/exclusive boundary
     * checks and the XL start-time lock are completed in Part B;
     * this Part A implementation already covers the three common
     * failure modes needed by the prototype tests:</p>
     *
     * <ul>
     *   <li>slot outside business hours,</li>
     *   <li>XL pet started at a time other than 09:00,</li>
     *   <li>no eligible groomer free at that moment.</li>
     * </ul>
     *
     * @param size      pet size derived from the breed
     * @param date      booking date
     * @param start     proposed start time
     * @param minutes   duration from P1
     * @param existing  committed appointments to check against
     * @return a free groomer able to handle the size
     * @throws SlotUnavailableException when no slot can be honoured
     */
    public Groomer assignGroomer(String size,
                                 LocalDate date,
                                 LocalTime start,
                                 int minutes,
                                 List<Appointment> existing)
            throws SlotUnavailableException {

        int startMinute = start.getHour() * 60 + start.getMinute();
        int endMinute   = startMinute + minutes;

        if (startMinute < GroomingRules.OPEN_MINUTE
                || endMinute > GroomingRules.CLOSE_MINUTE) {
            throw new SlotUnavailableException(
                    "Appointments must fit between 09:00 and 18:00.");
        }

        if ("XL".equals(size) && startMinute != GroomingRules.OPEN_MINUTE) {
            throw new SlotUnavailableException(
                    "XL dogs may only start at 09:00.");
        }

        LocalTime end = start.plusMinutes(minutes);
        int neededRank = SIZE_ORDER.indexOf(size);

        for (Groomer g : groomers) {
            int groomerRank = SIZE_ORDER.indexOf(g.maxSize());
            if (groomerRank < neededRank) {
                continue;
            }
            boolean busy = existing.stream()
                    .anyMatch(a -> a.overlaps(g.name(), date, start, end));
            if (!busy) {
                return g;
            }
        }

        throw new SlotUnavailableException(
                "No groomer able to handle size " + size
                        + " is free at " + start + " on " + date + ".");
    }
}