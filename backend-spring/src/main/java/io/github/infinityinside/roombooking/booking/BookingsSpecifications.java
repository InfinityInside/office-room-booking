package io.github.infinityinside.roombooking.booking;

import io.github.infinityinside.roombooking.persistence.LikePatterns;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;

/** The building blocks of the admin booking search. */
final class BookingSpecifications {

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
        String pattern = LikePatterns.contains(text);
        return (booking, query, cb) -> {
            Path<Object> user = booking.get("user");
            Expression<String> fullName = cb.concat(cb.concat(user.get("firstName"), " "), user.get("lastName"));
            return cb.or(
                    cb.like(cb.lower(booking.get("title")), pattern, LikePatterns.ESCAPE),
                    cb.like(cb.lower(fullName), pattern, LikePatterns.ESCAPE),
                    cb.like(cb.lower(user.get("email")), pattern, LikePatterns.ESCAPE));
        };
    }
}