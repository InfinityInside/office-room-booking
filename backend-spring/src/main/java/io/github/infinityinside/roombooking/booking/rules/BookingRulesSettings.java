package io.github.infinityinside.roombooking.booking.rules;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalTime;
import org.hibernate.annotations.Immutable;

/** The one row of booking_rules. Read-only for now; see docs/booking-rules.md. */
@Entity
@Table(name = "booking_rules")
@Immutable
class BookingRulesSettings {

    static final int ONLY_ROW_ID = 1;

    @Id
    private Integer id;

    private LocalTime openTime;
    private LocalTime closeTime;
    private int stepMinutes;
    private int minMinutes;
    private int maxMinutes;
    private int maxDaysAhead;

    /** For JPA only. */
    protected BookingRulesSettings() {
    }

    LocalTime getOpenTime() {
        return openTime;
    }

    LocalTime getCloseTime() {
        return closeTime;
    }

    int getStepMinutes() {
        return stepMinutes;
    }

    int getMinMinutes() {
        return minMinutes;
    }

    int getMaxMinutes() {
        return maxMinutes;
    }

    int getMaxDaysAhead() {
        return maxDaysAhead;
    }
}