package io.github.infinityinside.roombooking.booking.rules;

import io.github.infinityinside.roombooking.error.InvalidInputException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import org.springframework.stereotype.Component;

/** Checks a booking's times against the booking rules. The numbers refer to docs/booking-rules.md. */
@Component
public class BookingRulesValidator {

    private final Clock clock;

    public BookingRulesValidator(Clock clock) {
        this.clock = clock;
    }

    public void check(BookingRules rules, Instant start, Instant end) {
        if (!end.isAfter(start)) {
            throw new InvalidInputException("end", "Must be after the start.");
        }
        if (!start.isAfter(clock.instant())) {
            throw new InvalidInputException("start", "Must be in the future.");
        }

        ZonedDateTime localStart = start.atZone(rules.timeZone());
        ZonedDateTime localEnd = end.atZone(rules.timeZone());

        if (!onGrid(localStart, rules.stepMinutes())) {
            throw new InvalidInputException("start", "Must be on a %d-minute boundary.".formatted(rules.stepMinutes()));
        }

        if (!onGrid(localEnd, rules.stepMinutes())) {
            throw new InvalidInputException("end", "Must be on a %d-minute boundary.".formatted(rules.stepMinutes()));
        }

        long minutes = Duration.between(start, end).toMinutes();
        if (minutes < rules.minMinutes() || minutes > rules.maxMinutes()) {
            throw new InvalidInputException("end", "Must be %d to %d minutes after the start."
                    .formatted(rules.minMinutes(), rules.maxMinutes()));
        }

        if (localStart.toLocalTime().isBefore(rules.openTime())) {
            throw new InvalidInputException("start", "Must be at or after %s.".formatted(rules.openTime()));
        }

        if (!localEnd.toLocalDate().equals(localStart.toLocalDate()) || localEnd.toLocalTime().isAfter(rules.closeTime())) {
            throw new InvalidInputException("end", "Must be at or before %s on the same day.".formatted(rules.closeTime()));
        }

        LocalDate today = LocalDate.now(clock.withZone(rules.timeZone()));
        if (localStart.toLocalDate().isAfter(today.plusDays(rules.maxDaysAhead()))) {
            throw new InvalidInputException("start", "Must be at most %d days ahead.".formatted(rules.maxDaysAhead()));
        }
    }

    private static boolean onGrid(ZonedDateTime time, int stepMinutes) {
        return time.getSecond() == 0
                && time.getNano() == 0
                && time.getMinute() % stepMinutes == 0;
    }
}