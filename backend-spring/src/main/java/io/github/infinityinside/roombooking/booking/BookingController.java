package io.github.infinityinside.roombooking.booking;

import io.github.infinityinside.roombooking.api.BookingsApi;
import io.github.infinityinside.roombooking.api.model.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import io.github.infinityinside.roombooking.booking.rules.BookingRules;
import io.github.infinityinside.roombooking.booking.rules.BookingRulesService;
import io.github.infinityinside.roombooking.error.InvalidInputException;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
class BookingController implements BookingsApi {

    private static final DateTimeFormatter HOURS_AND_MINUTES = DateTimeFormatter.ofPattern("HH:mm");

    private final BookingRulesService rules;
    private final BookingService bookings;

    BookingController(BookingRulesService rules, BookingService bookings) {
        this.rules = rules;
        this.bookings = bookings;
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
        return ResponseEntity.ok(BookingMapper.toDto(bookings.cancel(bookingId)));
    }

    @Override
    public ResponseEntity<BookingDto> createBooking(NewBookingDto request) {
        Booking created = bookings.create(request.getRoomId(), request.getTitle(), request.getDescription(),
                request.getStart(), request.getEnd());
        return ResponseEntity.status(HttpStatus.CREATED).body(BookingMapper.toDto(created));
    }

    @Override
    public ResponseEntity<AdminBookingPageDto> listAllBookings(@Nullable LocalDate date, @Nullable Long roomId, @Nullable BookingStatusDto status, @Nullable String q, Integer page, Integer size) {
        var filter = new BookingService.AdminBookingFilter(
                date, roomId, status == null ? null : BookingStatus.valueOf(status.name()), q);
        return ResponseEntity.ok(BookingMapper.toAdminPageDto(bookings.findAll(filter, page, size)));
    }

    @Override
    public ResponseEntity<BookingPageDto> listMyBookings(String scope, Integer page, Integer size) {
        return ResponseEntity.ok(BookingMapper.toPageDto(bookings.findMine(parseScope(scope), page, size)));
    }

    private static BookingService.Scope parseScope(String scope) {
        return switch (scope) {
            case "upcoming" -> BookingService.Scope.UPCOMING;
            case "past" -> BookingService.Scope.PAST;
            default -> throw new InvalidInputException("scope", "Must be upcoming or past.");
        };
    }
}