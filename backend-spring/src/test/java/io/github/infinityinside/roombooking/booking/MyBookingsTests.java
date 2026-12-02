package io.github.infinityinside.roombooking.booking;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.infinityinside.roombooking.IntegrationTest;
import io.github.infinityinside.roombooking.room.Room;
import io.github.infinityinside.roombooking.room.RoomRepository;
import io.github.infinityinside.roombooking.security.TestUsers;
import io.github.infinityinside.roombooking.user.AppUser;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MockMvcTester.MockMvcRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
class MyBookingsTests {

    private static final Instant NOW = Instant.now();

    @Autowired private MockMvcTester mvc;
    @Autowired private TestUsers testUsers;
    @Autowired private RoomRepository rooms;
    @Autowired private BookingRepository bookings;

    private String myToken;
    private Booking yesterday;
    private Booking tomorrow;
    private Booking cancelledInThreeDays;
    private Booking colleaguesTomorrow;

    @BeforeEach
    void createBookings() {
        AppUser me = testUsers.create();
        myToken = testUsers.bearer(me);
        AppUser colleague = testUsers.create();
        Room aurora = rooms.save(new Room("Aurora", 1, 6, ""));
        Room cosmos = rooms.save(new Room("Cosmos", 2, 4, ""));

        yesterday = book(aurora, me, "Yesterday", -1);
        tomorrow = book(aurora, me, "Tomorrow", 1);
        book(aurora, me, "Day after", 2);
        cancelledInThreeDays = book(aurora, me, "Cancelled", 3);
        cancelledInThreeDays.cancel(NOW);
        colleaguesTomorrow = book(cosmos, colleague, "Not mine", 1);
    }

    // Listing

    @Test
    void upcomingHasMyConfirmedFutureBookingsSoonestFirst() {
        assertThat(list("upcoming", 1, 20))
                .hasStatusOk()
                .bodyJson()
                .isLenientlyEqualTo("""
                        { "page": 1, "size": 20, "totalItems": 2, "totalPages": 1,
                          "items": [ { "title": "Tomorrow", "room": { "name": "Aurora" } }, { "title": "Day after" } ] }
                        """);
    }

    @Test
    void pastHasEndedAndCancelledBookingsNewestFirst() {
        assertThat(list("past", 1, 20))
                .bodyJson()
                .extractingPath("$.items[*].title")
                .asArray()
                .containsExactly("Cancelled", "Yesterday");
    }

    @Test
    void pagesAreNumberedFromOne() {
        assertThat(list("upcoming", 2, 1))
                .bodyJson()
                .isLenientlyEqualTo("""
                        { "page": 2, "size": 1, "totalItems": 2, "totalPages": 2, "items": [ { "title": "Day after" } ] }
                        """);
    }

    @Test
    void rejectsAnUnknownScopeAndATooLargePage() {
        assertThat(list("someday", 1, 20)).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(list("upcoming", 1, 101)).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
    }

    // Cancelling

    @Test
    void cancelsMyFutureBooking() {
        assertThat(cancel(tomorrow, myToken))
                .hasStatusOk()
                .bodyJson()
                .isLenientlyEqualTo("""
                        { "title": "Tomorrow", "status": "CANCELLED" }
                        """);
    }

    @Test
    void othersBookingsAre404ExceptForAdmins() {
        assertThat(cancel(colleaguesTomorrow, myToken)).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(cancel(colleaguesTomorrow, testUsers.bearerForNewAdmin())).hasStatusOk();
    }

    @Test
    void cancelledAndStartedBookingsAre409() {
        assertThat(cancel(cancelledInThreeDays, myToken))
                .hasStatus(HttpStatus.CONFLICT)
                .bodyJson()
                .isLenientlyEqualTo("""
                        { "detail": "This booking is already cancelled." }
                        """);
        assertThat(cancel(yesterday, myToken)).hasStatus(HttpStatus.CONFLICT);
    }

    // Helpers

    /** A one-hour booking starting the given number of days from now. */
    private Booking book(Room room, AppUser user, String title, int daysFromNow) {
        Instant start = NOW.plus(Duration.ofDays(daysFromNow));
        return bookings.save(new Booking(room, user, title, "", start, start.plus(Duration.ofHours(1)), NOW));
    }

    private MockMvcRequestBuilder list(String scope, int page, int size) {
        return mvc.get().uri("/api/bookings/me")
                .param("scope", scope)
                .param("page", String.valueOf(page))
                .param("size", String.valueOf(size))
                .header(HttpHeaders.AUTHORIZATION, myToken);
    }

    private MockMvcRequestBuilder cancel(Booking booking, String bearer) {
        return mvc.post().uri("/api/bookings/" + booking.getId() + "/cancel")
                .header(HttpHeaders.AUTHORIZATION, bearer);
    }
}