package my.edu.taylors.ap.scenario.mine;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * A committed grooming appointment.
 *
 * <p>Seeded from {@code appointments.json} and copied to the
 * writable {@code runtime/appointments.json} on first start, so
 * that new bookings are persisted without modifying the read-only
 * seed file.</p>
 *
 * <p>Times are stored as {@link LocalTime} strings
 * (ISO {@code HH:mm}) and the date as an ISO
 * {@link LocalDate} string. The {@link #overlaps} method is used
 * by rule P4 to detect conflicts between two appointments
 * assigned to the same groomer on the same day.</p>
 *
 * @param appointmentId  unique booking identifier, e.g. "GR-0001"
 * @param petId          target pet (links to pets.json)
 * @param serviceCode    chosen service (links to services.json)
 * @param groomer        name of the assigned groomer
 * @param date           booking date in ISO form "YYYY-MM-DD"
 * @param start          start time in ISO form "HH:mm"
 * @param end            end time in ISO form "HH:mm"
 * @param priceSen       final total in sen at booking time
 * @param ownerId        owner of the pet (links to pets.json)
 */
public record Appointment(
        String appointmentId,
        String petId,
        String serviceCode,
        String groomer,
        String date,
        String start,
        String end,
        long priceSen,
        String ownerId) {

    /**
     * Returns {@code true} when this appointment conflicts with
     * the proposed slot for rule P4.
     *
     * <p>Two appointments conflict when:
     * <ul>
     *   <li>they are handled by the same groomer,</li>
     *   <li>they fall on the same calendar date, and</li>
     *   <li>their time ranges overlap (open interval:
     *       {@code startA < endB && startB < endA}).</li>
     * </ul>
     * </p>
     *
     * <p>Back-to-back bookings do NOT conflict: an appointment
     * ending at 10:00 and a new one starting at 10:00 are allowed
     * (the end time is treated as exclusive).</p>
     *
     * @param otherGroomer  groomer being considered for the new slot
     * @param otherDate     date of the new slot
     * @param otherStart    start time of the new slot
     * @param otherEnd      end time of the new slot
     * @return {@code true} when the two slots cannot co-exist
     */
    public boolean overlaps(String otherGroomer,
                            LocalDate otherDate,
                            LocalTime otherStart,
                            LocalTime otherEnd) {
        if (!groomer.equalsIgnoreCase(otherGroomer)) {
            return false;
        }
        if (!date.equals(otherDate.toString())) {
            return false;
        }
        LocalTime thisStart = LocalTime.parse(start);
        LocalTime thisEnd   = LocalTime.parse(end);
        return thisStart.isBefore(otherEnd) && otherStart.isBefore(thisEnd);
    }
}