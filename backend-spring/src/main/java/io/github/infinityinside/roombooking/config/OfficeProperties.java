package io.github.infinityinside.roombooking.config;

import java.time.ZoneId;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** The app.office.* settings. */
@ConfigurationProperties("app.office")
public record OfficeProperties(ZoneId timeZone) {
}