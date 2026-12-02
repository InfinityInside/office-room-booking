package io.github.infinityinside.roombooking.booking.rules;

import java.time.LocalTime;
import java.time.ZoneId;

/** The current booking rules, with the office's time zone they apply in. See docs/booking-rules.md. */
public record BookingRules(
        LocalTime openTime,
        LocalTime closeTime,
        int stepMinutes,
        int minMinutes,
        int maxMinutes,
        int maxDaysAhead,
        ZoneId timeZone) {
}