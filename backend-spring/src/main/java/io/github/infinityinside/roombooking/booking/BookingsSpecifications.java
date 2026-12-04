package io.github.infinityinside.roombooking.booking;

import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import java.time.Instant;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/** The building blocks of the admin booking search. */
final class BookingSpecifications {

    private static final char LIKE_ESCAPE = '\\';

    private BookingSpecifications() {
    }

    /** Overlaps [from, to): a booking crossing midnight belongs to both days, as on the timeline. */
    static Specification<Booking> overlaps(Instant from, Instant to) {
        return (booking, query, cb) -> cb.and(
                cb.lessThan(booking.get("startTime"), to),
                cb.greaterThan(booking.get("endTime"), from));
    }

    static Specification<Booking> inRoom(long roomId) {
        return (booking, query, cb) -> cb.equal(booking.get("room").get("id"), roomId);
    }

    static Specification<Booking> hasStatus(BookingStatus status) {
        return (booking, query, cb) -> cb.equal(booking.get("status"), status);
    }

    /** The title, the booker's full name, or their email contains the text, ignoring case. */
    static Specification<Booking> matches(String text) {
        String pattern = containsPattern(text);
        return (booking, query, cb) -> {
            Path<Object> user = booking.get("user");
            Expression<String> fullName = cb.concat(cb.concat(user.get("firstName"), " "), user.get("lastName"));
            return cb.or(
                    cb.like(cb.lower(booking.get("title")), pattern, LIKE_ESCAPE),
                    cb.like(cb.lower(fullName), pattern, LIKE_ESCAPE),
                    cb.like(cb.lower(user.get("email")), pattern, LIKE_ESCAPE));
        };
    }

    /** "50%" → "%50\%%": the user's text matches literally, anywhere in the value. */
    private static String containsPattern(String text) {
        String escaped = text.toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }
}