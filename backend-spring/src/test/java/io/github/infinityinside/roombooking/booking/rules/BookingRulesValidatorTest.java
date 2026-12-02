package io.github.infinityinside.roombooking.booking.rules;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.infinityinside.roombooking.error.InvalidInputException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

/** "Now" is Thursday 2030-01-10, 09:00 in Warsaw (08:00 UTC). */
class BookingRulesValidatorTest {

    private static final ZoneId WARSAW = ZoneId.of("Europe/Warsaw");
    private static final BookingRules RULES = new BookingRules(
            LocalTime.of(7, 0), LocalTime.of(20, 0), 15, 15, 240, 30, WARSAW);

    private final BookingRulesValidator validator =
            new BookingRulesValidator(Clock.fixed(Instant.parse("2030-01-10T08:00:00Z"), WARSAW));

    @Test
    void acceptsAValidBooking() {
        assertAccepted("2030-01-10T10:00", "2030-01-10T11:00");
    }

    // Rule 2
    @Test
    void endMustBeAfterStart() {
        assertRejected("2030-01-10T11:00", "2030-01-10T10:00", "end");
        assertRejected("2030-01-10T10:00", "2030-01-10T10:00", "end");
    }

    // Rule 3
    @Test
    void startMustBeInTheFuture() {
        assertRejected("2030-01-10T08:45", "2030-01-10T09:30", "start");
        assertRejected("2030-01-10T09:00", "2030-01-10T09:30", "start");
    }

    // Rule 5
    @Test
    void timesMustBeOnTheGrid() {
        assertRejected("2030-01-10T10:05", "2030-01-10T11:00", "start");
        assertRejected("2030-01-10T10:00", "2030-01-10T11:10", "end");
        assertRejected("2030-01-10T10:00:30", "2030-01-10T11:00", "start");
    }

    // Rule 6
    @Test
    void lengthMustBeWithinLimits() {
        assertAccepted("2030-01-10T10:00", "2030-01-10T14:00");
        assertRejected("2030-01-10T10:00", "2030-01-10T14:15", "end");
    }

    // Rule 7
    @Test
    void mustBeWithinOpeningHours() {
        assertAccepted("2030-01-11T07:00", "2030-01-11T08:00");
        assertAccepted("2030-01-11T19:00", "2030-01-11T20:00");
        assertRejected("2030-01-11T06:45", "2030-01-11T07:30", "start");
        assertRejected("2030-01-11T19:30", "2030-01-11T20:15", "end");
    }

    // Rule 4
    @Test
    void startMustBeAtMostMaxDaysAhead() {
        assertAccepted("2030-02-09T10:00", "2030-02-09T11:00");
        assertRejected("2030-02-10T10:00", "2030-02-10T11:00", "start");
    }

    @Test
    void checksWallClockTimesInTheOfficeTimeZone() {
        // 06:30 UTC is 07:30 in Warsaw: open. A server comparing in UTC would wrongly reject it.
        assertCode(Instant.parse("2030-01-11T06:30:00Z"), Instant.parse("2030-01-11T07:30:00Z")).doesNotThrowAnyException();
    }

    // Helpers

    /** A wall-clock time in the office, as an Instant. */
    private static Instant at(String localDateTime) {
        return LocalDateTime.parse(localDateTime).atZone(WARSAW).toInstant();
    }

    private void assertAccepted(String start, String end) {
        assertCode(at(start), at(end)).doesNotThrowAnyException();
    }

    private void assertRejected(String start, String end, String field) {
        assertThatThrownBy(() -> validator.check(RULES, at(start), at(end)))
                .isInstanceOfSatisfying(InvalidInputException.class,
                        exception -> assertThat(exception.getField()).isEqualTo(field));
    }

    private org.assertj.core.api.AbstractThrowableAssert<?, ? extends Throwable> assertCode(Instant start, Instant end) {
        return assertThatCode(() -> validator.check(RULES, start, end));
    }
}