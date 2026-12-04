package io.github.infinityinside.roombooking.config;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** The app.office.* settings. */
@ConfigurationProperties("app.office")
public record OfficeProperties(ZoneId timeZone) {

    /** The first moment of the given date in the office (see docs/booking-rules.md, "Day boundaries"). */
    public Instant startOf(LocalDate date) {
        return date.atStartOfDay(timeZone).toInstant();
    }
}