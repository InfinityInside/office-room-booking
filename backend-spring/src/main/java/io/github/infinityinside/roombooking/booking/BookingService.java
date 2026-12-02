package io.github.infinityinside.roombooking.booking;

import io.github.infinityinside.roombooking.booking.rules.BookingRulesService;
import io.github.infinityinside.roombooking.booking.rules.BookingRulesValidator;
import io.github.infinityinside.roombooking.error.ConflictException;
import io.github.infinityinside.roombooking.error.NotFoundException;
import io.github.infinityinside.roombooking.room.Room;
import io.github.infinityinside.roombooking.room.RoomService;
import io.github.infinityinside.roombooking.security.AuthenticatedUser;
import io.github.infinityinside.roombooking.user.AppUser;
import io.github.infinityinside.roombooking.user.AppUserRepository;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingService {

    private final BookingRepository bookings;
    private final RoomService rooms;
    private final AppUserRepository users;
    private final BookingRulesService rules;
    private final BookingRulesValidator rulesValidator;
    private final AuthenticatedUser currentUser;
    private final Clock clock;

    public BookingService(BookingRepository bookings, RoomService rooms, AppUserRepository users,
                          BookingRulesService rules, BookingRulesValidator rulesValidator,
                          AuthenticatedUser currentUser, Clock clock) {
        this.bookings = bookings;
        this.rooms = rooms;
        this.users = users;
        this.rules = rules;
        this.rulesValidator = rulesValidator;
        this.currentUser = currentUser;
        this.clock = clock;
    }

    /**
     * Books a room for the current user. Overlaps are rejected by the database (409).
     */
    @Transactional
    public Booking create(long roomId, String title, @Nullable String description, Instant start, Instant end) {
        Room room = rooms.getBookable(roomId);
        rulesValidator.check(rules.current(), start, end);
        AppUser user = users.getReferenceById(currentUser.id());
        Booking booking = new Booking(room, user, title.strip(), Objects.requireNonNullElse(description, ""),
                start, end, clock.instant());
        return bookings.save(booking);
    }

    public enum Scope { UPCOMING, PAST }

    /** One page of the current user's bookings. Pages are numbered from 1, as in the API. */
    @Transactional(readOnly = true)
    public Page<Booking> findMine(Scope scope, int page, int size) {
        long me = currentUser.id();
        Instant now = clock.instant();
        return switch (scope) {
            case UPCOMING -> bookings.findUpcoming(me, BookingStatus.CONFIRMED, now,
                    PageRequest.of(page - 1, size, Sort.by("startTime").ascending().and(Sort.by("id"))));
            case PAST -> bookings.findPast(me, BookingStatus.CANCELLED, now,
                    PageRequest.of(page - 1, size, Sort.by("startTime").descending().and(Sort.by("id").descending())));
        };
    }

    /** Cancels a booking of the current user, or any booking for admins. Others' bookings are 404. */
    @Transactional
    public Booking cancel(long bookingId) {
        Booking booking = bookings.findWithRoomById(bookingId)
                .filter(this::currentUserMayCancel)
                .orElseThrow(() -> NotFoundException.of("Booking", bookingId));
        try {
            booking.cancel(clock.instant());
        } catch (IllegalStateException exception) {
            throw new ConflictException(exception.getMessage());
        }
        return booking;
    }

    private boolean currentUserMayCancel(Booking booking) {
        return booking.getUser().getId() == currentUser.id() || currentUser.isAdmin();
    }
}