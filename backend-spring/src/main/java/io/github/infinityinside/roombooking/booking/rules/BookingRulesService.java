package io.github.infinityinside.roombooking.booking.rules;

import io.github.infinityinside.roombooking.config.OfficeProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingRulesService {

    private final BookingRulesSettingsRepository settings;
    private final OfficeProperties office;

    public BookingRulesService(BookingRulesSettingsRepository settings, OfficeProperties office) {
        this.settings = settings;
        this.office = office;
    }

    @Transactional(readOnly = true)
    public BookingRules current() {
        BookingRulesSettings row = settings.findById(BookingRulesSettings.ONLY_ROW_ID)
                .orElseThrow(() -> new IllegalStateException("The booking_rules row is missing."));
        return new BookingRules(
                row.getOpenTime(), row.getCloseTime(), row.getStepMinutes(),
                row.getMinMinutes(), row.getMaxMinutes(), row.getMaxDaysAhead(),
                office.timeZone());
    }
}