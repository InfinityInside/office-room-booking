package io.github.infinityinside.roombooking.booking;

import io.github.infinityinside.roombooking.booking.rules.BookingRulesService;
import io.github.infinityinside.roombooking.booking.rules.BookingRulesValidator;
import io.github.infinityinside.roombooking.room.Room;
import io.github.infinityinside.roombooking.room.RoomService;
import io.github.infinityinside.roombooking.security.AuthenticatedUser;
import io.github.infinityinside.roombooking.user.AppUser;
import io.github.infinityinside.roombooking.user.AppUserRepository;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

import org.jspecify.annotations.Nullable;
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
}