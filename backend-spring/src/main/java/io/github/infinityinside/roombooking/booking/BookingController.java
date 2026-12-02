package io.github.infinityinside.roombooking.booking;

import io.github.infinityinside.roombooking.api.BookingsApi;
import io.github.infinityinside.roombooking.api.model.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import io.github.infinityinside.roombooking.booking.rules.BookingRules;
import io.github.infinityinside.roombooking.booking.rules.BookingRulesService;
import org.jspecify.annotations.Nullable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
class BookingController implements BookingsApi {

    private static final DateTimeFormatter HOURS_AND_MINUTES = DateTimeFormatter.ofPattern("HH:mm");

    private final BookingRulesService rules;

    BookingController(BookingRulesService rules) {
        this.rules = rules;
    }

    @Override
    public ResponseEntity<BookingRulesDto> getBookingRules() {
        BookingRules current = rules.current();
        return ResponseEntity.ok(new BookingRulesDto()
                .openTime(current.openTime().format(HOURS_AND_MINUTES))
                .closeTime(current.closeTime().format(HOURS_AND_MINUTES))
                .stepMinutes(current.stepMinutes())
                .minMinutes(current.minMinutes())
                .maxMinutes(current.maxMinutes())
                .maxDaysAhead(current.maxDaysAhead())
                .timeZone(current.timeZone().getId()));
    }

    @Override
    public ResponseEntity<BookingDto> cancelBooking(Long bookingId) {
        return null;
    }

    @Override
    public ResponseEntity<BookingDto> createBooking(NewBookingDto input) {
        return null;
    }

    @Override
    public ResponseEntity<AdminBookingPageDto> listAllBookings(@Nullable LocalDate date, @Nullable Long roomId, @Nullable BookingStatusDto status, @Nullable String q, Integer page, Integer size) {
        return null;
    }

    @Override
    public ResponseEntity<BookingPageDto> listMyBookings(String scope, Integer page, Integer size) {
        return null;
    }
}